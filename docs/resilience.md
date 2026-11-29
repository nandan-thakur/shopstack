# Caching & Resilience (Phase 3)

Phase 3 layers performance and failure handling on top of the Phase 2 messaging system. Five mechanisms, each with a visible demo.

## 1. Redis cache-aside on user reads

`GET /users/{id}` in user-service is read-through by hand:

1. Look up `users::<id>` in Redis. Hit: return it, header `X-Cache: HIT`.
2. Miss: load from PostgreSQL, serialize the `UserResponse` to JSON, store with TTL 300s, return with `X-Cache: MISS`.

`PUT /users/{id}` (new in Phase 3) updates PostgreSQL and **evicts** `users::<id>`. Evict-on-write, not update-on-write: the next read repopulates from the source of truth, so a failed cache write can never serve stale data. The TTL bounds how long an out-of-band change could stay cached.

Why hand-rolled cache-aside instead of Spring's `@Cacheable`: the point is to show the pattern explicitly (key naming, TTL choice, invalidation point) rather than hide it behind an annotation. In an interview you get asked where the invalidation happens; here it is one line in `UserService.update`.

Reads scale horizontally: any number of user-service instances share the same Redis. Writes are still serialized through PostgreSQL.

## 2. Per-user rate limiting on order creation

`POST /orders` passes through `RateLimiterService` before anything else: a Resilience4j `RateLimiter` per user (`orders-user-<id>`), 5 permits per 10 seconds, zero wait. The 6th request inside a window gets `429 Too Many Requests` with a body naming the limit:

```json
{"status":429,"error":"Too Many Requests","message":"rate limit exceeded for user 2: max 5 orders per 10 seconds"}
```

Per-user, not global: one hot user cannot starve the rest. The limiter lives in the order-service JVM, which is the right place to show the concept; with multiple instances (Phase 4) the same shape moves to Redis (sliding window per key) so the limit holds across instances.

## 3. Circuit breaker on the user-service call

Order creation validates the user synchronously through `UserClient`. That call is wrapped in a Resilience4j circuit breaker named `user-service`:

- CLOSED: calls pass through. Failures (connection refused, 5xx) are counted.
- Opens when failures reach 50% over the last 10 calls (minimum 5 calls). While OPEN, calls fail fast with `503 user-service unavailable (circuit OPEN)`: no thread waits on a dead dependency.
- After 15s it goes HALF_OPEN and lets 2 probe calls through. Both succeed: CLOSED. Any failure: back to OPEN.

`GET /demo/circuit-breaker` reports the live state so the demo is observable. The fallback is a clean 503 to the caller, not a fabricated user: order creation genuinely needs the user to exist, so there is no safe degraded answer, and failing fast is the honest degradation.

The demo: stop user-service, place orders, watch 503s, watch the state flip to OPEN, restart, watch it close. Full script in [testing.md](testing.md).

## 4. Distributed tracing with Zipkin

All three request-facing services ship spans to Zipkin (`openzipkin/zipkin-slim:3` in compose) via Micrometer Tracing with the Brave bridge. Sampling is 100% so every request is traceable in a demo.

The interesting part is propagation: `UserClient` is a hand-built `RestClient`, not a proxied one, so it injects the current trace context (`traceparent` header) into the outgoing call explicitly. The result in Zipkin is one trace for `POST /orders` containing:

```
order-service   http post /orders        SERVER
order-service   get                       CLIENT  -> user-service
user-service    http get /users/{id}      SERVER
```

The outbox relay and the notification consumer also carry trace context, so the Kafka hop shows up in the same trace when the relay fires inside the sampling window. Query the API at `localhost:9411/api/v2/traces?serviceName=order-service` or use the UI.

## 5. Structured logging

user-service, order-service and notification-service log through a `logback-spring.xml` with the logstash JSON encoder. Every line is JSON with `@timestamp`, `level`, `logger_name`, `message`, and the tracing fields `traceId` / `spanId`:

```json
{"@timestamp":"2026-11-28T21:31:20.125+05:30","level":"INFO",
 "logger_name":"com.shopstack.order.outbox.OutboxRelay",
 "message":"relayed 1 outbox event(s) to order.events",
 "traceId":"6b0afad0f02ff82f9fe3d513c76b7e16","spanId":"9fe3d513c76b7e16"}
```

This closes the observability loop: an error in a log line gives you a `traceId`, that ID opens the full request tree in Zipkin, and each span's timestamps explain where the time went. In production these lines ship to Elasticsearch/Loki and the same `traceId` correlation works across the whole fleet.
