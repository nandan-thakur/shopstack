# Testing Phase 3

## Swagger UI (OpenAPI)

Each service documents itself with springdoc:

- user-service: http://localhost:8081/swagger-ui.html (includes the new `PUT /users/{id}`)
- order-service: http://localhost:8082/swagger-ui.html (includes /saga and /demo)
- notification-service: http://localhost:8083/swagger-ui.html

Specs at `/v3/api-docs` on each port. The gateway has no Swagger UI of its own; it proxies the APIs above.

## Postman

Import [postman/shopstack-phase-3.postman_collection.json](postman/shopstack-phase-3.postman_collection.json). It runs against the gateway (`{{gateway}}` = http://localhost:8080). Folders:

1. **Setup**: create a user.
2. **Cache**: read twice (MISS then HIT), update, read again (MISS with the new name). The `X-Cache` header is asserted in the test scripts.
3. **Rate limit**: 7 rapid order creates; the first 5 return 201, the rest 429.
4. **Resilience**: circuit-breaker state endpoint (run with user-service stopped to watch it open).
5. **Messaging** (unchanged from Phase 2): idempotent order + replay + notification check, all three saga outcomes.

## curl reference (all through the gateway :8080)

### Cache-aside and invalidation

```bash
# 1. create a user
curl -X POST localhost:8080/users -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com"}'

# 2. first read: X-Cache: MISS (loaded from PostgreSQL, stored in Redis)
curl -i localhost:8080/users/1 | grep -iE '^HTTP|X-Cache'

# 3. second read: X-Cache: HIT (served from Redis, key users::1, TTL 300s)
curl -i localhost:8080/users/1 | grep -iE '^HTTP|X-Cache'

# 4. update: writes PostgreSQL, evicts the cache key
curl -X PUT localhost:8080/users/1 -H 'Content-Type: application/json' \
  -d '{"name":"Asha Sharma"}'

# 5. read again: MISS with the updated name, then HIT
curl -i localhost:8080/users/1 | grep -iE '^HTTP|X-Cache|"name"'
```

Inspect Redis directly: `docker exec shopstack-redis redis-cli get 'users::1'`.

### Per-user rate limiting

```bash
# limit is 5 orders per 10 seconds per user; the 6th returns 429
for i in 1 2 3 4 5 6 7; do curl -s -o /dev/null -w "%{http_code} " \
  -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":2,"productName":"Mouse","quantity":1,"unitPrice":25}'; done
# -> 201 201 201 201 201 429 429

# the 429 body names the limit
curl -s -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":2,"productName":"Mouse","quantity":1,"unitPrice":25}'
# -> {"status":429,"message":"rate limit exceeded for user 2: max 5 orders per 10 seconds",...}

# other users are unaffected; the window refills after 10s
```

### Circuit breaker

```bash
# steady state
curl localhost:8080/demo/circuit-breaker      # {"state":"CLOSED","name":"user-service"}

# stop user-service (docker stop, or kill the jar), then place orders:
for i in 1 2 3 4 5 6; do curl -s -o /dev/null -w "%{http_code} " \
  -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'; sleep 1; done
# -> 503 503 ... and after the failure threshold:
curl localhost:8080/demo/circuit-breaker      # {"state":"OPEN","name":"user-service"}

# while OPEN, calls fail fast with 503 "user-service unavailable (circuit OPEN)"
# after 15s the breaker half-opens (2 probes); successful calls close it again:
curl localhost:8080/demo/circuit-breaker      # {"state":"CLOSED",...}
```

### Distributed tracing (Zipkin)

```bash
# place an order, then find its trace
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'
curl 'localhost:9411/api/v2/traces?serviceName=order-service&limit=5'
```

An order-create trace has spans from both services: `order-service http post /orders` (SERVER), the client span of the user call, and `user-service http get /users/{id}` (SERVER). Browse the same in the Zipkin UI at http://localhost:9411 (Find a trace, serviceName=order-service). Sampling is 100% (`management.tracing.sampling.probability: 1.0`).

### Structured logs

user-service, order-service and notification-service log JSON via the logstash encoder. Every line carries `traceId` and `spanId`, so you can follow one request across services:

```bash
# grab a trace id from Zipkin, then:
grep '"traceId":"6b0a..."' services/order-service/logs/*.log
```

### Messaging and saga (unchanged from Phase 2)

Idempotent order creation, outbox relay, notification consumer and the saga demo work as before; see the Phase 2 collection or `scripts/demo-phase2.sh`. Note the rate limiter now caps order creation at 5 per 10s per user, so pace the loops.

## One-shot script

`scripts/demo-phase3.sh` runs the cache MISS/HIT/evict cycle and the rate-limit burst against the gateway. The breaker demo needs user-service stopped, so it stays manual (steps above).
