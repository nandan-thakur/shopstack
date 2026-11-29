# Architecture (Phase 4)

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
  nginx :80 -> 2x user-service, 2x order-service (round-robin)
  auth-service :8084 (JWT issuer)   MongoDB :27017 (notifications)
  PostgreSQL :5432 (shopstack_users / shopstack_orders / shopstack_auth)
  Redis :6379 (user cache)   Zipkin :9411 (traces from all services)
```

- **Gateway** routes `/users`, `/orders`, `/demo`, `/saga`, `/notifications` to services discovered through Eureka (`lb://` URIs): no hardcoded hosts.
- **Outbox pattern**: order-service writes the order AND the `OrderCreated` event to its own database in one transaction. A scheduled relay publishes pending outbox rows to Kafka. The API response never depends on Kafka being up.
- **notification-service** consumes `order.events` and stores a notification per order. It is idempotent (unique `(order_id, channel)`), so at-least-once delivery is safe.
- **Cache-aside**: user-service caches `GET /users/{id}` in Redis (`users::<id>`, TTL 300s) and evicts on update. `X-Cache: HIT|MISS` on the response shows which path served the read.
- **Resilience in order-service**: a per-user rate limiter (5 orders / 10s, 429 beyond that) guards order creation, and a circuit breaker wraps the synchronous user-service call: on sustained failures it opens and fails fast with 503 until user-service recovers.
- **Tracing**: all services ship spans to Zipkin (100% sampling). One `POST /orders` trace covers gateway, order-service and the user-service call. Logs are JSON with `traceId` on every line.
- **auth-service** owns credentials (BCrypt hashes in `shopstack_auth`) and issues HS256 JWTs. user-service and order-service validate tokens locally with the shared secret (`JwtAuthFilter` in common/): mutating requests need a token, reads stay open.
- **nginx** on :80 round-robins across two instances each of user-service and order-service, with passive failover (`max_fails`/`fail_timeout`). See [scaling.md](scaling.md).
- **notification-service** stores notifications in MongoDB. The idempotency guarantee is a unique compound index on `(orderId, channel)`.
- Each service still owns its datastore. Kafka topics are the only shared contracts.
