# ShopStack - Phase 1: Foundation

Interview-prep e-commerce backend. This branch is **Phase 1**: two Spring Boot services on PostgreSQL, with REST APIs, Flyway migrations, validation, pagination, and a synchronous service-to-service call.

## Services

| Service | Port | Database | Owns |
|---------|------|----------|------|
| user-service | 8081 | `shopstack_users` | user CRUD |
| order-service | 8082 | `shopstack_orders` | orders; verifies users via REST call to user-service |

## Prerequisites

- Java 25, Maven 3.9+
- Docker (PostgreSQL via compose)

## Run

```bash
docker compose up -d postgres          # PostgreSQL 16 on :5432, creates both databases
mvn package -DskipTests
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar
```

## Try it

```bash
# Create and fetch users
curl -X POST localhost:8081/users -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com"}'
curl localhost:8081/users/1
curl 'localhost:8081/users?page=0&size=10'

# Place an order (order-service verifies the user with a sync call)
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Mechanical keyboard","quantity":1,"unitPrice":149.99}'

# Paginated orders for a user
curl 'localhost:8082/orders?userId=1&page=0&size=5'

# Indexing / N+1 demo: seed data, then compare
curl -X POST 'localhost:8082/demo/seed?users=100&ordersPerUser=50'
curl 'localhost:8082/demo/n-plus-one?users=25'
curl 'localhost:8082/demo/index-comparison?userId=1&lookups=50'
```

## Test and explore

- **Swagger UI**: http://localhost:8081/swagger-ui.html (user-service) and http://localhost:8082/swagger-ui.html (order-service)
- **Postman**: import [docs/postman/shopstack-phase-1.postman_collection.json](docs/postman/shopstack-phase-1.postman_collection.json)
- **curl + demo script**: [docs/testing.md](docs/testing.md), or run `scripts/demo-phase1.sh`

Full API reference: [docs/api.md](docs/api.md). The demo is explained in [docs/demos/indexing-and-n-plus-one.md](docs/demos/indexing-and-n-plus-one.md).

## Errors

All services return the same error shape (`ApiError` in `common/`): 400 with per-field violations, 404, 409 on duplicate email.

## Docs

[docs/](docs/index.md): architecture, API, runbook, decisions.
