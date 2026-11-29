# Architecture (Phase 1)

```
                ┌──────────────────────────────┐
                │        PostgreSQL 16         │
                │  shopstack_users             │
                │  shopstack_orders            │
                └───────▲─────────────▲────────┘
                        │             │
              ┌─────────┴───┐   ┌─────┴────────┐
              │ user-service│   │ order-service│
              │    :8081    │◄──│    :8082     │
              └─────────────┘   └──────────────┘
                                 (UserClient:
                                  sync REST GET /users/{id})
```

- **One database per service** on a shared PostgreSQL instance. No cross-database foreign keys: order-service stores `user_id` and verifies it through the user-service API, not a join.
- **common/** holds the shared error shape (`ApiError`), exception mapping (`GlobalExceptionHandler`), and pagination envelope (`PageResponse`). Same error contract in every service.
- Schema ownership: each service runs its own Flyway migrations from its own classpath (`src/main/resources/db/migration`).
- `ddl-auto: validate`: Hibernate never changes the schema; Flyway is the only writer.
