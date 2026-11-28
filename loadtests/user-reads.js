import http from 'k6/http';
import { check } from 'k6';

// Read load: hammer GET /users/1 and watch latency collapse once the Redis cache is warm.
// Reads are unauthenticated. Run right after a restart to see the first MISS, all later HITs.
export const options = {
    vus: 50,
    duration: '30s',
    thresholds: {
        http_req_duration: ['p(95)<50'], // cache hits should be single-digit ms
    },
};

const BASE = __ENV.GATEWAY || 'http://localhost:8080';

export default function () {
    const res = http.get(`${BASE}/users/1`);
    check(res, {
        'ok': (r) => r.status === 200,
        'served from cache': (r) => r.headers['X-Cache'] === 'HIT',
    });
}
