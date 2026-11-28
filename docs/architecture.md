# Architecture

## Phase 1 (foundation)

Two Spring Boot services behind no gateway, talking to one PostgreSQL instance (one database per service):

- **user-service** (8081): user CRUD.
- **order-service** (8082): orders; verifies users with a synchronous REST call to user-service.
- **common**: shared error handling and DTOs.

Later phases add a gateway and discovery (Phase 2), Redis and Resilience4j (Phase 3), nginx, auth-service and MongoDB (Phase 4). See each branch's docs for the architecture at that point.
