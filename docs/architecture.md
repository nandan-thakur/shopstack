# Architecture (Phase 3)

```
                        ┌────────────┐
        client ───────► │  gateway   │ :8080
                        └─────┬──────┘
              lb:// via       │        ┌────────────┐
              discovery ◄─────┼───────►│ discovery  │ :8761 (Eureka)
                        ┌─────┴───────┐└────────────┘
        ┌───────────────┼─────────────┬──────────────────┐
        ▼               ▼             ▼                  ▼
  user-service   order-service   notification-service   ...
     :8081          :8082             :8083
        │               │  outbox          ▲
        │               ▼  relay           │ consumes
        │        order.events ──────► Kafka :9092
        ▼
  PostgreSQL :5432 (shopstack_users / shopstack_orders / shopstack_notifications)
  Redis :6379 (user cache)   Zipkin :9411 (traces from all services)
```

- **Gateway** routes `/users`, `/orders`, `/demo`, `/saga`, `/notifications` to services discovered through Eureka (`lb://` URIs): no hardcoded hosts.
- **Outbox pattern**: order-service writes the order AND the `OrderCreated` event to its own database in one transaction. A scheduled relay publishes pending outbox rows to Kafka. The API response never depends on Kafka being up.
- **notification-service** consumes `order.events` and stores a notification per order. It is idempotent (unique `(order_id, channel)`), so at-least-once delivery is safe.
- **Cache-aside**: user-service caches `GET /users/{id}` in Redis (`users::<id>`, TTL 300s) and evicts on update. `X-Cache: HIT|MISS` on the response shows which path served the read.
- **Resilience in order-service**: a per-user rate limiter (5 orders / 10s, 429 beyond that) guards order creation, and a circuit breaker wraps the synchronous user-service call: on sustained failures it opens and fails fast with 503 until user-service recovers.
- **Tracing**: all services ship spans to Zipkin (100% sampling). One `POST /orders` trace covers gateway, order-service and the user-service call. Logs are JSON with `traceId` on every line.
- Each service still owns its database. Kafka topics are the only shared contracts.
