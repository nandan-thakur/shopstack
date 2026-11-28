# Runbook (Phase 1)

## Start everything

```bash
docker compose up -d postgres
mvn package -DskipTests          # from the repo root
java -jar services/user-service/target/user-service-0.1.0-SNAPSHOT.jar &
java -jar services/order-service/target/order-service-0.1.0-SNAPSHOT.jar &
```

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
