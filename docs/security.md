# Security (Phase 4)

## Model

auth-service owns credentials and issues tokens; every other service validates tokens locally. There is no token introspection call per request.

```
client -> auth-service :8084   POST /auth/register, POST /auth/login
client <- auth-service          { "token": "<JWT>", "tokenType": "Bearer", "expiresIn": 3600 }
client -> any service           Authorization: Bearer <JWT>
```

- Tokens are **JWT HS256**: HMAC-SHA256 over the payload with one shared secret (`JWT_SECRET`, a dev default is checked in and clearly named `shopstack-dev-secret-change-me-...`).
- Claims: `sub` = auth user id, `email`, `name`, `iat`, `exp` (TTL 1h by default, `JWT_TTL_SECONDS`).
- Passwords are stored as **BCrypt** hashes in auth-service's own database (`shopstack_auth`), never anywhere else.

## What is protected

The shared `JwtAuthFilter` in `common/` is registered by user-service and order-service:

- **Mutating requests** (POST/PUT/DELETE/PATCH) require a valid Bearer token: 401 otherwise.
- **Reads** (GET) stay open, so the Phase 1-3 demos (pagination, cache headers, breaker state) still work without a token.
- `/actuator`, `/swagger-ui`, `/v3/api-docs` are always open.

Validation is pure signature + expiry checking with the shared secret, so it costs microseconds and adds no network hop. The tradeoff versus introspection or JWKS: revocation requires waiting out the TTL (bounded at 1h), and rotating the secret means restarting every service. Both are the right call for a system of this size and a deliberate interview talking point.

## Why a shared filter instead of Spring Security's resource server

The filter is 60 lines and readable in one sitting: `shouldNotFilter` encodes the read/write split, `doFilterInternal` parses and verifies, failures write the same `ApiError` JSON shape the rest of the API uses. It shows the mechanics (header parsing, claims, 401 semantics) that `@EnableWebSecurity` would hide.

## Demo

```bash
# register + login
curl -X POST localhost:8084/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com","password":"correct horse"}'
TOKEN=$(curl -s -X POST localhost:8084/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"correct horse"}' | jq -r .token)

# mutating call without a token -> 401
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'

# same call with the token -> 201
curl -X POST localhost:8082/orders -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"userId":1,"productName":"Cable","quantity":1,"unitPrice":5}'
```

## Deliberately out of scope

Refresh tokens, roles/authorities, per-endpoint scopes, TLS termination (nginx is where that would go), secret management (Vault/KMS in a real deployment). Each is a one-paragraph extension of what is here.
