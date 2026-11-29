# Scaling (Phase 4)

## Multi-instance with nginx

compose now includes nginx as an edge load balancer on port 80, round-robining across **two instances each** of user-service and order-service:

```bash
docker compose up -d                        # infra + nginx
mvn package -DskipTests
# instance 1 of each (default ports)
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
# instance 2 of each
SERVER_PORT=8091 java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
SERVER_PORT=8092 java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
```

`curl localhost:80/users/1` now alternates between the two user-service instances. `nginx/nginx.conf` sets `max_fails=2 fail_timeout=10s`, so a dead instance leaves the rotation passively after two failures; open source nginx has no active health checks, which is exactly why the gateway/Eureka path (client-side discovery) is the better answer for internal traffic.

## Why the services scale horizontally without code changes

- **Stateless requests**: JWT validation is local (shared secret), so any instance can serve any request. No session affinity needed.
- **State lives in shared stores**: PostgreSQL, Redis, MongoDB, Kafka. Two instances see the same data.
- **Eureka** registers each instance; the gateway's `lb://` routes already load-balance between them (RoundRobin by default).

## What does NOT scale yet, on purpose

- **The rate limiter is per-JVM.** Two order-service instances mean 10 orders per 10s per user, not 5. The fix is a Redis-backed sliding window shared by all instances; the interface (`RateLimiterService.checkOrderCreation`) is already the single seam to change.
- **The outbox relay would double-publish** with two order-service instances. Kafka consumers dedupe (notification-service is idempotent), so it stays correct, just wasteful. The fix is a leader latch or a `SELECT ... FOR UPDATE SKIP LOCKED` claim on outbox rows.
- **Zipkin and Eureka are single nodes.** Fine for a dev box; a real deployment clusters them.
