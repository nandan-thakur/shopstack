# Roadmap

1. **Phase 1 - Foundation** (this branch). Two services, REST APIs, PostgreSQL + Flyway, validation, pagination, sync inter-service call, indexing and N+1 demo.
2. **Phase 2 - Messaging.** Kafka, transactional outbox, notification-service consumer, idempotency, saga with compensation, Spring Cloud Gateway, Eureka discovery.
3. **Phase 3 - Caching & resilience.** Redis cache-aside with invalidation, per-user rate limiting, circuit breaker with fallback, distributed tracing (Zipkin), structured logging.
4. **Phase 4 - Scaling & security.** nginx load balancing with multiple instances per service, auth-service with JWT, notification-service on MongoDB, k6 load tests, JVM tuning notes.
