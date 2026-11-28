# Runbook (Phase 4)

## Start everything

```bash
docker compose up -d             # postgres + kafka + redis + mongo + zipkin + nginx
mvn package -DskipTests          # from the repo root
java -jar discovery/target/discovery-0.1.0-SNAPSHOT.jar &
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
java -jar services/notification-service/target/notification-service-0.1.0-SNAPSHOT.jar &
java -jar gateway/target/gateway-0.1.0-SNAPSHOT.jar &
```

Start order matters only for noise in the logs: Eureka first if you want clean registration, but every client retries until discovery is up. The outbox relay likewise retries until Kafka is up.

Readiness: `curl localhost:8081/actuator/health` and `curl localhost:8082/actuator/health` return `{"status":"UP"}` once Flyway has migrated their databases.

## Configuration

| Env var | Default | Used by |
|---------|---------|---------|
| `USER_DB_URL` | `jdbc:postgresql://localhost:5432/shopstack_users` | user-service |
| `ORDER_DB_URL` | `jdbc:postgresql://localhost:5432/shopstack_orders` | order-service |
| `DB_USER` / `DB_PASSWORD` | `shopstack` / `shopstack` | both |
| `USER_SERVICE_URL` | `http://localhost:8081` | order-service (UserClient) |

## Reset

```bash
docker compose down -v   # drops the volume, databases are recreated on next up
```

| `KAFKA_SERVERS` | `localhost:9092` | order-service, notification-service |
| `EUREKA_URL` | `http://localhost:8761/eureka` | every service |
| `NOTIFICATION_DB_URL` | `jdbc:postgresql://localhost:5432/shopstack_notifications` | notification-service |
