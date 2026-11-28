# Testing Phase 2

## Swagger UI (OpenAPI)

Each service documents itself with springdoc:

- user-service: http://localhost:8081/swagger-ui.html
- order-service: http://localhost:8082/swagger-ui.html (includes /saga and /demo)
- notification-service: http://localhost:8083/swagger-ui.html

Specs at `/v3/api-docs` on each port. The gateway has no Swagger UI of its own; it proxies the APIs above.

## Postman

Import [postman/shopstack-phase-2.postman_collection.json](postman/shopstack-phase-2.postman_collection.json). It runs against the gateway (`{{gateway}}` = http://localhost:8080). Run "Setup" first, then "Messaging" top to bottom: the replay request must return `200` with `Idempotency-Replayed: true`.

## curl reference (all through the gateway :8080)

### Messaging flow

```bash
# 1. user
curl -X POST localhost:8080/users -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com"}'

# 2. order with an idempotency key (201)
curl -i -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-1' \
  -d '{"userId":1,"productName":"USB-C hub","quantity":1,"unitPrice":49.99}'

# 3. ~3s later the notification exists (outbox -> Kafka -> consumer)
curl 'localhost:8080/notifications?userId=1'

# 4. replay: 200 + Idempotency-Replayed: true, same order id, no new notification
curl -i -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-1' \
  -d '{"userId":1,"productName":"USB-C hub","quantity":1,"unitPrice":49.99}'
```

### Saga

```bash
# success: status CONFIRMED
curl -X POST localhost:8080/saga/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Desk lamp","quantity":1,"unitPrice":29.99}'

# payment declined: status CANCELLED
curl -X POST localhost:8080/saga/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"decline-test keyboard","quantity":1,"unitPrice":50}'

# out of stock: payment refunded (compensation), status CANCELLED
curl -X POST localhost:8080/saga/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"oos laptop","quantity":1,"unitPrice":999}'
```

Watch compensation in the order-service log: `refunded pay-...`, `CANCELLED after compensation`.

### Platform

```bash
curl localhost:8761/eureka/apps        # registered services (XML)
curl localhost:8080/orders?userId=1    # gateway routes via lb:// + discovery
```

### Indexing / N+1 demo (unchanged from Phase 1)

```bash
curl -X POST 'localhost:8080/demo/seed?users=100&ordersPerUser=50'
curl 'localhost:8080/demo/n-plus-one?users=25'
curl 'localhost:8080/demo/index-comparison?userId=1'
```

## One-shot script

`scripts/demo-phase2.sh` runs the full flow against the gateway: user, idempotent order (twice), notification check, all three saga outcomes.
