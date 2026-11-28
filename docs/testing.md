# Testing Phase 1

Three ways to poke at the system: Swagger UI, the Postman collection, or curl.

## Swagger UI (OpenAPI)

Both services expose springdoc:

- user-service: http://localhost:8081/swagger-ui.html (spec: /v3/api-docs)
- order-service: http://localhost:8082/swagger-ui.html (spec: /v3/api-docs)

Every endpoint, request body, and error response is documented there and can be executed in the browser.

## Postman

Import [postman/shopstack-phase-1.postman_collection.json](postman/shopstack-phase-1.postman_collection.json). Collection variables `userService` and `orderService` point at localhost; change them if you run elsewhere. The folders mirror the flows below, including the failure cases.

## curl reference

### user-service (:8081)

```bash
# Create (201)
curl -X POST localhost:8081/users -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com"}'

# Duplicate email (409)
curl -X POST localhost:8081/users -H 'Content-Type: application/json' \
  -d '{"name":"Asha Again","email":"asha@example.com"}'

# Validation failure (400, per-field violations)
curl -X POST localhost:8081/users -H 'Content-Type: application/json' \
  -d '{"name":"","email":"not-an-email"}'

# Fetch (200 / 404)
curl localhost:8081/users/1
curl localhost:8081/users/999

# Paginated list
curl 'localhost:8081/users?page=0&size=10'
```

### order-service (:8082)

```bash
# Place an order (201; verifies the user via a sync call to user-service)
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Mechanical keyboard","quantity":2,"unitPrice":149.99}'

# Unknown user (404 from the UserClient check)
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -d '{"userId":999,"productName":"Ghost","quantity":1,"unitPrice":9.99}'

# Validation failure (400)
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"","quantity":0,"unitPrice":-5}'

# Fetch / list
curl localhost:8082/orders/1
curl 'localhost:8082/orders?userId=1&page=0&size=5'
```

### Demo: indexing and N+1

```bash
curl -X POST 'localhost:8082/demo/seed?users=100&ordersPerUser=50'
curl 'localhost:8082/demo/n-plus-one?users=25'          # 25 queries vs 1
curl 'localhost:8082/demo/index-comparison?userId=1'    # Seq Scan vs Index Scan plans + timings
```

Expected shapes and what to look for: [demos/indexing-and-n-plus-one.md](demos/indexing-and-n-plus-one.md).

### Health

```bash
curl localhost:8081/actuator/health
curl localhost:8082/actuator/health
```

## One-shot script

`scripts/demo-phase1.sh` runs the whole happy path plus the failure cases and prints each status code. Requires both services running.
