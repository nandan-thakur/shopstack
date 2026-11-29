---
layout: home
title: ShopStack
hero:
  name: ShopStack
  text: An e-commerce backend, built to learn
  tagline: "Interview-prep microservices on Spring Boot 4 and Java 25, built in four phases: REST and PostgreSQL, Kafka outbox and saga, Redis and resilience, then JWT, nginx, MongoDB and k6."
  actions:
    - theme: brand
      text: Run it
      link: /run
    - theme: alt
      text: Architecture
      link: /architecture
    - theme: alt
      text: GitHub
      link: https://github.com/nandan-thakur/shopstack
features:
  - title: Messaging
    details: Transactional outbox, idempotent consumers and an order saga over Kafka.
    link: /messaging
  - title: Caching and resilience
    details: Redis cache-aside, rate limiting, circuit breaker, Zipkin tracing and structured logs.
    link: /resilience
  - title: Security
    details: Auth service issuing HS256 JWTs, validated locally by user and order service.
    link: /security
  - title: Scaling
    details: Two instances of user and order service behind nginx, with k6 load tests.
    link: /scaling
  - title: Test it your way
    details: Swagger UI, a Postman collection, curl recipes and a demo script.
    link: /testing
  - title: Decisions explained
    details: Why an outbox, why cache-aside, why a gateway, and the trade-offs behind each.
    link: /decisions
---

## How it fits together

<div class="diagram"><svg viewBox="0 0 880 400" role="img" aria-label="ShopStack architecture" xmlns="http://www.w3.org/2000/svg"><defs><marker id="ah" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" class="arrowhead"/></marker></defs><text class="cap" x="20" y="26">EDGE</text><rect class="accent" x="20" y="38" width="400" height="52" rx="10"/><text class="t1" x="220.0" y="61" text-anchor="middle">nginx :80</text><text class="t2" x="220.0" y="79" text-anchor="middle">round-robin over 2 instances</text><rect class="accent" x="460" y="38" width="400" height="52" rx="10"/><text class="t1" x="660.0" y="61" text-anchor="middle">gateway :8080</text><text class="t2" x="660.0" y="79" text-anchor="middle">routes by path via Eureka</text><text class="cap" x="20" y="124">SERVICES</text><rect class="box" x="20" y="136" width="195" height="52" rx="10"/><text class="t1" x="117.5" y="159" text-anchor="middle">auth-service</text><text class="t2" x="117.5" y="177" text-anchor="middle">:8084</text><rect class="box" x="235" y="136" width="195" height="52" rx="10"/><text class="t1" x="332.5" y="159" text-anchor="middle">user-service</text><text class="t2" x="332.5" y="177" text-anchor="middle">x2 :8081 :8091</text><rect class="box" x="450" y="136" width="195" height="52" rx="10"/><text class="t1" x="547.5" y="159" text-anchor="middle">order-service</text><text class="t2" x="547.5" y="177" text-anchor="middle">x2 :8082 :8092</text><rect class="box" x="665" y="136" width="195" height="52" rx="10"/><text class="t1" x="762.5" y="159" text-anchor="middle">notification-svc</text><text class="t2" x="762.5" y="177" text-anchor="middle">:8083</text><line class="line" x1="220" y1="90" x2="330" y2="136" marker-end="url(#ah)"/><line class="line" x1="220" y1="90" x2="545" y2="136" marker-end="url(#ah)"/><line class="line" x1="660" y1="90" x2="117" y2="136" marker-end="url(#ah)"/><line class="line" x1="660" y1="90" x2="330" y2="136" marker-end="url(#ah)"/><line class="line" x1="660" y1="90" x2="545" y2="136" marker-end="url(#ah)"/><line class="line" x1="660" y1="90" x2="760" y2="136" marker-end="url(#ah)"/><text class="cap" x="20" y="262">DATA AND INFRA</text><rect class="store" x="20" y="274" width="195" height="52" rx="10"/><text class="t1" x="117.5" y="297" text-anchor="middle">PostgreSQL</text><text class="t2" x="117.5" y="315" text-anchor="middle">users, orders, auth</text><rect class="store" x="235" y="274" width="195" height="52" rx="10"/><text class="t1" x="332.5" y="297" text-anchor="middle">Redis</text><text class="t2" x="332.5" y="315" text-anchor="middle">cache, rate limit</text><rect class="store" x="450" y="274" width="195" height="52" rx="10"/><text class="t1" x="547.5" y="297" text-anchor="middle">Kafka</text><text class="t2" x="547.5" y="315" text-anchor="middle">order.events, outbox</text><rect class="store" x="665" y="274" width="195" height="52" rx="10"/><text class="t1" x="762.5" y="297" text-anchor="middle">MongoDB</text><text class="t2" x="762.5" y="315" text-anchor="middle">notifications</text><line class="line" x1="117" y1="188" x2="117" y2="274" marker-end="url(#ah)"/><line class="line" x1="330" y1="188" x2="330" y2="274" marker-end="url(#ah)"/><line class="line" x1="545" y1="188" x2="545" y2="274" marker-end="url(#ah)"/><line class="line" x1="760" y1="188" x2="760" y2="274" marker-end="url(#ah)"/><text class="t2" x="20" y="366">Eureka :8761 for discovery. Zipkin :9411 for traces.</text></svg></div>

## Every page

- [Architecture](architecture.md)
- [Security: JWT auth](security.md)
- [Scaling: multi-instance behind nginx](scaling.md)
- [Resilience: caching, rate limiting, circuit breaker, tracing, logging](resilience.md)
- [Messaging: outbox, idempotency, saga](messaging.md)
- [JVM tuning notes](jvm-tuning.md)
- [API reference](api.md)
- [Runbook](run.md)
- [Testing: Swagger, Postman, curl, k6](testing.md)
- [Demo: indexing and the N+1 problem](demos/indexing-and-n-plus-one.md)
- [Decisions](decisions.md)
- [Roadmap](roadmap.md)

**main is the complete system (all four phases merged). The `phase-1` to `phase-4` branches hold each stage as it was built.**
