# Decisions

## Why a synchronous call from order-service to user-service

Phase 1 keeps it simple: an order must reference a real user, and the cheapest correct check is `GET /users/{id}` before insert. The tradeoff is known and deliberate: order creation now depends on user-service being up. Phase 3 puts a circuit breaker with a fallback on this call, and Phase 2 removes the hard dependency for the post-create work by moving notifications to events.

## Why one database per service

Services own their data. There is no `FOREIGN KEY` from `orders.user_id` to `users.id`: that would couple order-service's schema to user-service's and make independent deployment meaningless. Consistency is checked at the application layer instead.

## Why Flyway with ddl-auto: validate

`ddl-auto: update` hides schema changes from review and drifts from production. Migrations are code: numbered, reviewed, and identical in every environment. Hibernate only validates that the mapping matches the migrated schema.

## Why identity primary keys (not UUIDs) in Phase 1

`BIGINT IDENTITY` keeps joins and indexes small and the demo data readable. The tradeoff (ids are guessable, inserts serialize on one sequence) is a Phase 4 scaling discussion, documented rather than hidden.

## Why Math.clamp for page size

Unbounded `size` lets a client request the whole table in one response. Clamping to 100 is a one-line guard that every list endpoint gets for free.

## Why the outbox instead of writing to Kafka directly

`save(order); kafka.send(event)` is two systems, no shared transaction. The outbox makes the database the single commit point and turns Kafka delivery into a retryable background job. Cost: up to ~2s of extra latency and a polling loop. For this system's event volume that trade is obviously right.

## Why the relay marks published AFTER send, and accepts duplicates

Marking before send would make a crash lose events. After-send plus consumer idempotency converts at-least-once into effectively-once. Exactly-once semantics would need Kafka transactions or a dedup store; the simpler pair (outbox + idempotent consumer) covers this system.

## Why orchestration for the saga demo

Two steps (payment, inventory) with explicit compensation reads much better as one orchestrator class than as three services reacting to events. Choreography wins when many services join the flow; at this size it only scatters the logic.

## Why Eureka instead of just hardcoded URLs

The gateway's `lb://` routes and Phase 4's multiple instances per service both need a registry. Hardcoded URLs would make Phase 4's load balancing a config file edit per instance.
