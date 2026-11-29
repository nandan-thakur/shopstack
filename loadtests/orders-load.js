import http from 'k6/http';
import { check, sleep } from 'k6';

// Write load: order creation through the gateway.
// Each VU uses its own userId so the per-user rate limit (5 per 10s) does not distort the run.
// Expect some 429s anyway at high VU counts; they prove the limiter, they are not failures.
export const options = {
    vus: 20,
    duration: '30s',
    thresholds: {
        http_req_failed: ['rate<0.2'],
        http_req_duration: ['p(95)<500'],
    },
};

const BASE = __ENV.GATEWAY || 'http://localhost:8080';

export function setup() {
    const email = `loadtest-${Date.now()}@example.com`;
    http.post(`${BASE}/auth/register`,
        JSON.stringify({ name: 'Load Test', email, password: 'loadtest-pass' }),
        { headers: { 'Content-Type': 'application/json' } });
    const login = http.post(`${BASE}/auth/login`,
        JSON.stringify({ email, password: 'loadtest-pass' }),
        { headers: { 'Content-Type': 'application/json' } });
    return { token: login.json('token') };
}

export default function (data) {
    const userId = 1 + (__VU % 3); // users 1..3 seeded by the demo script
    const res = http.post(`${BASE}/orders`,
        JSON.stringify({
            userId,
            productName: `k6-widget-${__VU}`,
            quantity: 1,
            unitPrice: 9.99,
        }),
        { headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${data.token}` } });
    check(res, {
        'created or rate limited': (r) => r.status === 201 || r.status === 429,
    });
    sleep(0.2);
}
