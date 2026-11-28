# ShopStack

Interview-prep e-commerce backend, built phase by phase. Java 25, Spring Boot 4, Maven parent-POM monorepo, PostgreSQL. Each phase lands on its own branch and adds one layer of the stack.

## Layout

```
shopstack/
├── pom.xml                  # parent POM (packaging: pom)
├── docker-compose.yml       # local infrastructure (PostgreSQL for now)
├── docs/                    # full documentation, grows per phase
├── common/                  # shared code (error handling, DTOs, utils)
└── services/
    ├── user-service/
    └── order-service/
```

## Phases

| Branch  | Focus |
|---------|-------|
| `main`    | Repo skeleton only, no implementation |
| `phase-1` | Foundation: two services, REST, PostgreSQL, Flyway, pagination, validation, sync service-to-service call |
| `phase-2` | Messaging: Kafka, outbox pattern, notification consumer, idempotency, saga, API gateway, service discovery |
| `phase-3` | Caching & resilience: Redis cache-aside, rate limiting, circuit breaker, distributed tracing, structured logging |
| `phase-4` | Scaling & security: nginx load balancing, JWT auth service, MongoDB, k6 load tests, JVM tuning |

Each branch's README covers what that phase does, prerequisites, and exact run steps.

## Requirements

- Java 25
- Maven 3.9+
- Docker (for local infrastructure)

## Documentation

See [docs/](docs/index.md).
