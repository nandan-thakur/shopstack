# Messaging: outbox, idempotency, saga

## Transactional outbox

The naive `save(order); kafka.send(event)` has a dual-write problem: crash between the two and the event is gone (or the order is). Phase 2 writes both to PostgreSQL in one transaction (`outbox_events` table, migration V3). `OutboxRelay` polls every 2s, publishes to `order.events`, marks rows published.

Guarantees and their limits:

- Event and order can never disagree: one commit.
- Publish-then-mark means a crash between them re-sends: **at-least-once**. Consumers must be idempotent.
- The relay preserves order by processing one batch in id order and stopping on the first failure.

## Idempotency (two different kinds)

1. **Producer side (API)**: clients send `Idempotency-Key` on `POST /orders`. A unique partial index on `(user_id, idempotency_key)` makes a retry return the original order (`200` + `Idempotency-Replayed: true`) instead of a duplicate, even under concurrent retries.
2. **Consumer side**: notification-service records one notification per `(order_id, channel)` with a unique constraint, so a re-delivered event is a no-op. Kafka gives at-least-once delivery; idempotent consumers make it effectively-once.

## Saga (orchestrated)

`POST /saga/orders` runs: create PENDING order -> authorize payment -> reserve inventory -> CONFIRMED. Mock gateways fail on command (product name contains `decline` or `oos`) so the failure path is demonstrable:

- payment fails -> order CANCELLED, nothing to compensate
- inventory fails -> payment refunded (compensation in reverse order), order CANCELLED

Talking points: orchestration vs choreography, why compensation is not a rollback (the payment really happened; the refund is a new business action), and why each step is its own transaction (a saga step must be committable before the next step runs).
