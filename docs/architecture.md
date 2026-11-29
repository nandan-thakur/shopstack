# Architecture (Phase 2)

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
```

- **Gateway** routes `/users`, `/orders`, `/demo`, `/saga`, `/notifications` to services discovered through Eureka (`lb://` URIs): no hardcoded hosts.
- **Outbox pattern**: order-service writes the order AND the `OrderCreated` event to its own database in one transaction. A scheduled relay publishes pending outbox rows to Kafka. The API response never depends on Kafka being up.
- **notification-service** consumes `order.events` and stores a notification per order. It is idempotent (unique `(order_id, channel)`), so at-least-once delivery is safe.
- Each service still owns its database. Kafka topics are the only shared contracts.
