# JVM Tuning Notes (Phase 4)

Baseline: Java 25, Spring Boot 4, services running as plain jars. These notes pair with the k6 scripts in [loadtests/](../loadtests); measure before and after changing anything.

## Heap sizing per service

Observed steady-state RSS after warm-up (single instance, light load):

| Service | Suggested heap | Why |
|---------|----------------|-----|
| gateway | 256 MB | WebFlux + Netty, almost no heap pressure |
| discovery | 256 MB | registry is tiny |
| user-service | 384 MB | JPA + Redis client; cache reads keep the heap cool |
| order-service | 512 MB | busiest: JPA + Kafka producer + Resilience4j state |
| notification-service | 256 MB | consumer + Mongo writes |
| auth-service | 256 MB | BCrypt is CPU-bound, not heap-bound |

Always set both: `-Xms512m -Xmx512m`. Equal min/max avoids heap-resize pauses during load ramps, which is when you are measuring.

## Garbage collector

- **G1 (default)** is right for every service here: heaps are small, pauses are already under 10ms.
- **ZGC** (`-XX:+UseZGC`) is worth it only if a heap grows past ~4 GB (a real user-service with a large local cache). Generational ZGC in Java 25 has low throughput cost, but at these heap sizes G1 wins.
- Watch, don't guess: `-Xlog:gc*:file=gc.log:time,uptime,level,tags` and look at pause distribution under `k6 run loadtests/orders-load.js`, not at idle.

## The flags that actually matter in containers

```
-XX:MaxRAMPercentage=75.0    # heap sized relative to the container limit, not host RAM
-XX:+UseContainerSupport     # default since 11; CPU limits drive the fork/join and GC thread pools
```

A 1-core container running with host-tuned thread counts is the classic cause of "slow in Docker, fast on my laptop."

## Throughput levers seen in this codebase

- **Kafka producer**: `batch.size` 16KB + `linger.ms` defaults already batch well; the outbox relay's 2s poll dominates event latency, not the producer.
- **BCrypt work factor**: default 10 costs ~60-100ms per login. That is the right place to spend CPU; do not lower it to make load tests pretty.
- **Tomcat threads** (`server.tomcat.threads.max`, default 200): order creation blocks on the user-service call, so threads park waiting on I/O. Under load, watch `http_server_requests_seconds` and Tomcat's busy-thread metric before raising it.
- **Zipkin reporter** sends spans async; 100% sampling is a demo setting. In production drop `management.tracing.sampling.probability` to 0.1 before blaming tracing overhead.

## Startup

`-XX:TieredStopAtLevel=1` and AppCDS (`-XX:SharedArchiveFile`) cut startup to under 2s per service. Worth it for dev loops; irrelevant for long-running prod processes.

## Rules

1. One change at a time, measured with the same k6 script.
2. p95 latency and allocation rate from GC logs are the evidence; "feels faster" is not.
3. Document any flag you keep, with the measurement that justified it.
