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

## Why HS256 shared-secret JWTs instead of token introspection

Validation is local: microseconds, no network hop, services stay independent of auth-service's uptime. The cost is revocation (wait out the 1h TTL) and secret rotation (restart every service). At this scale both are acceptable; an introspection endpoint or JWKS/RS256 is the documented upgrade path, not a missing feature.

## Why the JWT check is a hand-written filter, not Spring Security

The filter is 60 lines that show header parsing, claim verification and 401 semantics. `spring-boot-starter-security` would do the same job behind two annotations and teach nothing. The filter also writes the same ApiError JSON the rest of the API uses, which the default security entry point does not.

## Why reads stay unauthenticated

Catalog-style reads (users, orders, notifications, demo endpoints) are not sensitive in this system, and keeping them open keeps the Phase 1-3 demos and the cache/rate-limit tests runnable without a token dance. The split is one method check in `shouldNotFilter`; tightening it later is a one-line change.

## Why notification-service moved to MongoDB

Notifications are write-once, read-by-user, append-shaped documents with no joins: the exact profile a document store fits. The migration also demonstrates polyglot persistence deliberately: one service moved, the others stayed relational because orders and users have invariants and relationships that belong in PostgreSQL. The idempotency guarantee moved too, from a unique constraint to a unique compound index on `(orderId, channel)`.

## Why nginx at the edge when the gateway already load-balances

They solve different problems. The gateway is client-side discovery (Eureka) for internal traffic; nginx is a dumb, fast edge that spreads external traffic across instances with passive failover and would terminate TLS in production. Running both shows the two patterns side by side, which is the point of Phase 4.

## Why the rate limiter is documented as per-JVM instead of fixed

Moving the limiter to Redis is the known next step, but doing it in Phase 3 would have hidden the distinction between per-instance and global limits. Phase 4's multi-instance setup makes the limitation visible (two instances = double the effective limit) and scaling.md names the exact seam to change.
