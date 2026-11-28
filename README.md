# ShopStack - Phase 3: Caching & Resilience

Phase 3 makes the system fast and fault-tolerant: Redis cache-aside reads with invalidation, per-user rate limiting on order creation, a circuit breaker with fallback on the user-service call, distributed tracing with Zipkin, and structured JSON logs.

## Services

| Service | Port | Database | Role |
|---------|------|----------|------|
| gateway | 8080 | - | single entry point, routes by path via discovery |
| discovery | 8761 | - | Eureka registry |
| user-service | 8081 | `shopstack_users` | user CRUD, Redis cache-aside on reads |
| order-service | 8082 | `shopstack_orders` | orders, outbox relay, saga, rate limiter, circuit breaker |
| notification-service | 8083 | `shopstack_notifications` | consumes `order.events`, stores notifications |
| kafka | 9092 | - | event bus (KRaft, single node) |
| postgres | 5432 | - | one instance, one database per service |
| redis | 6379 | - | user cache (`users::<id>`, TTL 300s) |
| zipkin | 9411 | - | trace collection and UI |

## Prerequisites

- Java 25, Maven 3.9+
- Docker (PostgreSQL, Kafka, Redis, Zipkin via compose)

## Run

```bash
docker compose up -d                          # postgres + kafka + redis + zipkin
mvn package -DskipTests
java -jar discovery/target/discovery-0.1.0-SNAPSHOT.jar &
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
java -jar services/notification-service/target/notification-service-0.1.0-SNAPSHOT.jar &
java -jar gateway/target/gateway-0.1.0-SNAPSHOT.jar &
```

Everything is reachable through the gateway on **8080**. Direct ports still work for debugging. Eureka console: http://localhost:8761, Zipkin UI: http://localhost:9411.

## Phase 3 use cases

```bash
# Cache-aside: first read is a MISS (PostgreSQL), second is a HIT (Redis)
curl -i localhost:8080/users/1 | grep -i x-cache    # X-Cache: MISS
curl -i localhost:8080/users/1 | grep -i x-cache    # X-Cache: HIT

# Invalidation: update evicts the key, next read is a MISS with fresh data
curl -X PUT localhost:8080/users/1 -H 'Content-Type: application/json' \
  -d '{"name":"Asha Sharma"}'
curl -i localhost:8080/users/1 | grep -i x-cache    # X-Cache: MISS

# Rate limiting: 5 orders per 10s per user, then 429
for i in 1 2 3 4 5 6; do curl -s -o /dev/null -w "%{http_code} " \
  -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":2,"productName":"Mouse","quantity":1,"unitPrice":25}'; done

# Circuit breaker: stop user-service, watch 503s, then OPEN state
curl localhost:8080/demo/circuit-breaker            # {"state":"CLOSED",...}
# (stop user-service, place a few orders -> 503 "user-service unavailable")
curl localhost:8080/demo/circuit-breaker            # {"state":"OPEN",...}

# Tracing: order create produces a trace spanning both services
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'
curl 'localhost:9411/api/v2/traces?serviceName=order-service&limit=5'
```

Logs are JSON (logstash encoder) with `traceId`/`spanId` on every line, so a trace ID from Zipkin greps straight into the logs.

## Test and explore

- **Swagger UI**: user-service :8081, order-service :8082, notification-service :8083, each at `/swagger-ui.html`
- **Postman**: import [docs/postman/shopstack-phase-3.postman_collection.json](docs/postman/shopstack-phase-3.postman_collection.json) (runs against the gateway on :8080)
- **curl + demo script**: [docs/testing.md](docs/testing.md), or run `scripts/demo-phase3.sh`

Docs: [docs/](docs/index.md) - architecture, [resilience](docs/resilience.md) (caching, rate limiting, circuit breaker, tracing), [messaging](docs/messaging.md), API reference, runbook, decisions.
