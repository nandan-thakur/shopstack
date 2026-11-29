# Testing Phase 4

## Swagger UI (OpenAPI)

Each service documents itself with springdoc:

- auth-service: http://localhost:8084/swagger-ui.html (register/login)
- user-service: http://localhost:8081/swagger-ui.html
- order-service: http://localhost:8082/swagger-ui.html
- notification-service: http://localhost:8083/swagger-ui.html

Specs at `/v3/api-docs` on each port. The gateway proxies all of them; nginx fronts only user and order traffic.

## Postman

Import [postman/shopstack-phase-4.postman_collection.json](postman/shopstack-phase-4.postman_collection.json). It runs against the gateway (`{{gateway}}` = http://localhost:8080). Run **Auth** first: "Login" saves the token into the collection variable `{{token}}`, which every mutating request then sends. The "401 without token" request asserts the rejection.

## curl reference

### Auth

```bash
# register (201), then login -> token (TTL 1h)
curl -X POST localhost:8080/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com","password":"correct horse"}'
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"correct horse"}' | jq -r .token)

# wrong password -> 401 {"message":"invalid email or password"}
# duplicate email -> 409
```

### Protected mutations

```bash
# no token -> 401 "missing bearer token"
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'

# garbage token -> 401 "invalid or expired token"
curl -X POST localhost:8080/orders -H 'Authorization: Bearer nope.nope.nope' \
  -H 'Content-Type: application/json' -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'

# valid token -> 201
curl -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'

# reads stay open: GET /users/1, /orders, /notifications, /demo/... all work without a token
```

This applies to every mutating endpoint: POST /users, PUT /users/{id}, POST /orders, POST /saga/orders, POST /demo/seed.

### Notification service on MongoDB

```bash
curl 'localhost:8080/notifications?userId=1'
# ids are Mongo ObjectIds now: "id":"6b0afcf3421b690ed8efe7b0"
# inspect directly: docker exec shopstack-mongo mongosh shopstack_notifications --eval 'db.notifications.find()'
```

The idempotency guarantee moved with the data: a unique compound index on `(orderId, channel)` rejects duplicate deliveries, and the consumer catches `DuplicateKeyException`.

### nginx multi-instance load balancing

Requires the two extra instances (`SERVER_PORT=8091/8092`, see README). nginx listens on :80.

```bash
# round-robin: watch the upstream alternate
docker logs shopstack-nginx --tail 8        # or the container's access log
for i in 1 2 3 4; do curl -s -o /dev/null localhost:80/users/1; done

# failover: stop one instance, requests keep returning 200
kill <pid of instance 2>
curl -s -o /dev/null -w '%{http_code}\n' localhost:80/users/1
```

Round-robin is the default policy. `max_fails=2 fail_timeout=10s` in [nginx/nginx.conf](../nginx/nginx.conf) drops a dead instance from rotation after two failures.

### Load tests (k6)

```bash
k6 run -e GATEWAY=http://localhost:8080 loadtests/user-reads.js    # 50 VUs of cached reads, p95 < 50ms
k6 run -e GATEWAY=http://localhost:8080 loadtests/orders-load.js   # 20 VUs of order writes with auth
```

`orders-load.js` registers and logs in during setup, then each VU rotates across user ids so the 5-per-10s rate limit does not dominate the run; 429s are counted as proof of the limiter, not failures. Pair with [docs/jvm-tuning.md](jvm-tuning.md): capture GC logs before changing any flag.

## One-shot script

`scripts/demo-phase4.sh` runs auth (register/login), the 401/201 auth split, a Mongo-backed notification check, and a round-robin sample against nginx on :80.
