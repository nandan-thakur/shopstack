# ShopStack - Phase 2: Messaging

Phase 2 adds asynchronous messaging and the platform layer: Kafka with the transactional outbox, a notification consumer, idempotent order creation, an orchestrated saga, an API gateway, and Eureka service discovery.

## Services

| Service | Port | Database | Role |
|---------|------|----------|------|
| gateway | 8080 | - | single entry point, routes by path via discovery |
| discovery | 8761 | - | Eureka registry |
| user-service | 8081 | `shopstack_users` | user CRUD |
| order-service | 8082 | `shopstack_orders` | orders, outbox relay, saga |
| notification-service | 8083 | `shopstack_notifications` | consumes `order.events`, stores notifications |
| kafka | 9092 | - | event bus (KRaft, single node) |
| postgres | 5432 | - | one instance, one database per service |

## Prerequisites

- Java 25, Maven 3.9+
- Docker (PostgreSQL + Kafka via compose)

## Run

```bash
docker compose up -d                          # postgres + kafka
mvn package -DskipTests
java -jar discovery/target/discovery-0.1.0-SNAPSHOT.jar &
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
java -jar services/notification-service/target/notification-service-0.1.0-SNAPSHOT.jar &
java -jar gateway/target/gateway-0.1.0-SNAPSHOT.jar &
```

Everything is reachable through the gateway on **8080**. Direct ports still work for debugging. Eureka console: http://localhost:8761.

## Phase 2 use cases

```bash
# Order placed -> event flows through the outbox -> notification stored
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: first-order-1' \
  -d '{"userId":1,"productName":"Mechanical keyboard","quantity":1,"unitPrice":149.99}'
sleep 3
curl 'localhost:8080/notifications?userId=1'

# Idempotency: same key again -> 200 with Idempotency-Replayed, no duplicate
curl -i -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: first-order-1' \
  -d '{"userId":1,"productName":"Mechanical keyboard","quantity":1,"unitPrice":149.99}'

# Saga: payment step fails ("decline"), order is cancelled by compensation
curl -X POST localhost:8080/saga/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"decline-test keyboard","quantity":1,"unitPrice":50}'

# Saga: inventory step fails ("oos"), payment is refunded, order cancelled
curl -X POST localhost:8080/saga/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"oos laptop","quantity":1,"unitPrice":999}'
```

## Test and explore

- **Swagger UI**: user-service :8081, order-service :8082, notification-service :8083, each at `/swagger-ui.html`
- **Postman**: import [docs/postman/shopstack-phase-2.postman_collection.json](docs/postman/shopstack-phase-2.postman_collection.json) (runs against the gateway on :8080)
- **curl + demo script**: [docs/testing.md](docs/testing.md), or run `scripts/demo-phase2.sh`

Docs: [docs/](docs/index.md) - architecture, [messaging](docs/messaging.md) (outbox, idempotency, saga), API reference, runbook, decisions.
