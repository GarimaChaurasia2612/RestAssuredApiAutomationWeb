/**
 * k6 Spike Test – Users API
 * ==========================
 * Simulates a sudden traffic spike to test system resilience.
 *
 * Run:
 *   k6 run k6/spike-test.js --env BASE_URL=https://staging-api.example.com
 */

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const errorRate = new Rate('errors');

export const options = {
    stages: [
        { duration: '10s', target: 5   },   // baseline
        { duration: '10s', target: 200 },   // spike
        { duration: '30s', target: 200 },   // hold spike
        { duration: '10s', target: 5   },   // recover
        { duration: '20s', target: 0   },   // ramp-down
    ],
    thresholds: {
        http_req_duration: ['p(99)<2000'],  // 99th percentile under 2s during spike
        errors:            ['rate<0.05'],   // max 5% errors during spike
    },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const HEADERS  = { 'Content-Type': 'application/json' };

export default function () {
    const res = http.get(`${BASE_URL}/users/1`, { headers: HEADERS });
    const ok = check(res, {
        'status is 200 or 404': (r) => [200, 404].includes(r.status),
    });
    errorRate.add(!ok);
    sleep(0.1);
}
