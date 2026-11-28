# Load tests (k6)

- `user-reads.js` - read load against the cached `GET /users/1`: 50 VUs, p95 target under 50ms, asserts `X-Cache: HIT`.
- `orders-load.js` - write load on `POST /orders`: registers and logs in during setup, 20 VUs, tolerates (and counts) 429s from the per-user rate limiter.

```bash
k6 run -e GATEWAY=http://localhost:8080 loadtests/user-reads.js
k6 run -e GATEWAY=http://localhost:8080 loadtests/orders-load.js
```

Measure with GC logging on (`-Xlog:gc*:file=gc.log`) when pairing results with [../docs/jvm-tuning.md](../docs/jvm-tuning.md).
