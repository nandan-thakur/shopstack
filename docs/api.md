# API Reference (Phase 4)

All endpoints are available through the gateway on **8080**; direct service ports are in parentheses.

## user-service (:8081)

### POST /users
Create a user.

```bash
curl -X POST localhost:8081/users -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com"}'
```

`201`:
```json
{"id":1,"name":"Asha","email":"asha@example.com","createdAt":"2026-11-28T15:10:00Z"}
```

- `400` invalid body; the `violations` array lists each field error.
- `409` email already registered.

### GET /users/{id}
`200` with the user, or `404`. Responses carry `X-Cache: HIT` when served from Redis, `X-Cache: MISS` when loaded from PostgreSQL (and cached for the next read, TTL 300s).

### PUT /users/{id}
Update the user's name. Writes PostgreSQL and evicts the cache key, so the next GET is a MISS with fresh data.

```bash
curl -X PUT localhost:8081/users/1 -H 'Content-Type: application/json' \
  -d '{"name":"Asha Sharma"}'
```

`200` with the updated user; `404` if unknown; `400` on validation errors.

### GET /users?page=0&size=20
Paginated list (size clamped to 1-100):
```json
{"content":[...],"page":0,"size":20,"totalElements":1,"totalPages":1}
```

## auth-service (:8084)

### POST /auth/register
```bash
curl -X POST localhost:8084/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com","password":"correct horse"}'
```
`201` with `{id, name, email}`. `409` duplicate email; `400` on validation errors (password must be 8-72 chars).

### POST /auth/login
```bash
curl -X POST localhost:8084/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"correct horse"}'
```
`200` with `{token, tokenType: "Bearer", expiresIn}`. `401` invalid email or password.

Send the token as `Authorization: Bearer <token>` on every mutating request to user-service or order-service. Missing or invalid tokens get `401`; GET requests need no token.

## order-service (:8082)

### POST /orders
Place an order. Calls user-service first; unknown users are rejected.

```bash
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Mechanical keyboard","quantity":2,"unitPrice":149.99}'
```

`201` with the stored order (`totalAmount` is computed server-side). `404` if the user does not exist; `400` on validation errors; `429` when the user exceeds 5 orders per 10 seconds; `503` while the user-service circuit breaker is open.

### GET /orders/{id}
`200` or `404`.

### GET /demo/circuit-breaker
Live state of the breaker around the user-service call: `{"state":"CLOSED|OPEN|HALF_OPEN","name":"user-service"}`.

### GET /orders?userId=1&page=0&size=5
Paginated orders for one user.

## Error shape (all services)

```json
{
  "timestamp":"2026-11-28T15:10:00Z",
  "status":400,
  "error":"Bad Request",
  "message":"Validation failed",
  "path":"/users",
  "violations":[{"field":"email","message":"email must be valid"}]
}
```

## Saga (order-service, via gateway :8080)

### POST /saga/orders
Runs the orchestrated saga (payment -> inventory -> confirm). Body matches `POST /orders`. Product names containing `decline` fail payment; `oos` fails inventory. The response order shows the final `status`: `CONFIRMED` or `CANCELLED`.

## Idempotency

`POST /orders` accepts an `Idempotency-Key` header. Replays return `200` with header `Idempotency-Replayed: true` and the original order.

## notification-service (:8083)

### GET /notifications?userId=1&page=0&size=20
Paginated notifications created from consumed `OrderCreated` events.
