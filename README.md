# ShopStack

An interview-prep e-commerce backend: a Spring Boot 4 / Java 25 microservices system built in four phases, from a two-service REST foundation to a load-balanced, JWT-secured, fully observable platform. **main carries the complete system; the `phase-1` to `phase-4` branches are kept as-is so each stage can be studied and run on its own.**

- **Phase 1 - Foundation** (`phase-1` branch): user-service + order-service, REST APIs, PostgreSQL + Flyway, validation, pagination, sync inter-service call, indexing and N+1 demo.
- **Phase 2 - Messaging** (`phase-2`): Kafka, transactional outbox, notification-service consumer, idempotency, saga with compensation, Spring Cloud Gateway, Eureka discovery.
- **Phase 3 - Caching & resilience** (`phase-3`): Redis cache-aside with invalidation, per-user rate limiting, circuit breaker with fallback, Zipkin tracing, structured logging.
- **Phase 4 - Scaling & security** (`phase-4`): nginx load balancing across multiple instances, auth-service issuing JWTs validated locally, notification-service on MongoDB, k6 load tests, JVM tuning notes.

What follows describes the complete system on main.

## Services

| Service | Port | Database | Role |
|---------|------|----------|------|
| nginx | 80 | - | edge LB, round-robin over 2 instances of user/order-service |
| gateway | 8080 | - | single entry point, routes by path via discovery |
| discovery | 8761 | - | Eureka registry |
| user-service | 8081, 8091 | `shopstack_users` | user CRUD, Redis cache-aside on reads |
| order-service | 8082, 8092 | `shopstack_orders` | orders, outbox relay, saga, rate limiter, circuit breaker |
| notification-service | 8083 | MongoDB `shopstack_notifications` | consumes `order.events`, stores notifications |
| auth-service | 8084 | `shopstack_auth` | register/login, issues HS256 JWTs |
| kafka | 9092 | - | event bus (KRaft, single node) |
| postgres | 5432 | - | users, orders, auth databases |
| mongo | 27017 | - | notification documents |
| redis | 6379 | - | user cache (`users::<id>`, TTL 300s) |
| zipkin | 9411 | - | trace collection and UI |

## Prerequisites

- Java 25, Maven 3.9+
- Docker (PostgreSQL, Kafka, Redis, MongoDB, Zipkin, nginx via compose)
- k6 (only for the load tests in [loadtests/](loadtests))

## Run

```bash
docker compose up -d                          # postgres + kafka + redis + mongo + zipkin + nginx
mvn package -DskipTests
java -jar discovery/target/discovery-0.1.0-SNAPSHOT.jar &
java -jar services/auth-service/target/auth-service-0.1.0-SNAPSHOT.jar &
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
java -jar services/notification-service/target/notification-service-0.1.0-SNAPSHOT.jar &
java -jar gateway/target/gateway-0.1.0-SNAPSHOT.jar &
# second instances for the nginx load balancer
SERVER_PORT=8091 java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
SERVER_PORT=8092 java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
```

Three entry points: **nginx on :80** (load-balanced multi-instance), the **gateway on :8080** (discovery-routed), and direct service ports for debugging. Eureka console: http://localhost:8761, Zipkin UI: http://localhost:9411.

## Phase 4 use cases

```bash
# Register and get a token
curl -X POST localhost:8080/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com","password":"correct horse"}'
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"correct horse"}' | jq -r .token)

# Mutating calls now need the token; reads stay open
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'        # 401
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'        # 201

# nginx load balancing: watch the upstream alternate in nginx's access log
for i in 1 2 3 4; do curl -s -o /dev/null localhost:80/users/1; done

# Notifications now come from MongoDB (note the ObjectId)
curl 'localhost:8080/notifications?userId=1'

# Load tests
k6 run -e GATEWAY=http://localhost:8080 loadtests/user-reads.js     # cached reads, p95 target <50ms
k6 run -e GATEWAY=http://localhost:8080 loadtests/orders-load.js    # write load with auth
```

## Test and explore

- **Swagger UI**: user :8081, order :8082, notification :8083, auth :8084, each at `/swagger-ui.html`
- **Postman**: import [docs/postman/shopstack-phase-4.postman_collection.json](docs/postman/shopstack-phase-4.postman_collection.json)
- **curl + demo script**: [docs/testing.md](docs/testing.md), or run `scripts/demo-phase4.sh`

Docs: [docs/](docs/index.md) - [security](docs/security.md) (JWT model), [scaling](docs/scaling.md) (multi-instance), [resilience](docs/resilience.md), [messaging](docs/messaging.md), [JVM tuning](docs/jvm-tuning.md), API reference, runbook, decisions.
