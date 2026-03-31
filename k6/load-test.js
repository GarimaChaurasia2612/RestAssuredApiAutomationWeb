/**
 * k6 Load Test – Users API
 * =========================
 * Ramps up to 50 virtual users, holds for 1 minute, then ramps down.
 *
 * Prerequisites:
 *   brew install k6          (macOS)
 *   sudo apt install k6      (Ubuntu)
 *   choco install k6         (Windows)
 *
 * Run (local):
 *   k6 run k6/load-test.js \
 *       --env BASE_URL=https://staging-api.example.com \
 *       --env API_KEY=your-api-key
 *
 * Run with HTML report:
 *   k6 run k6/load-test.js --out json=k6/results.json
 *   k6 run k6/load-test.js --out influxdb=http://localhost:8086/k6
 *
 * SLAs enforced via thresholds (build fails if violated):
 *   p95 response time < 500ms
 *   Error rate < 1%
 */

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

// ─── Custom Metrics ──────────────────────────────────────────────────────────
const errorRate     = new Rate('errors');
const getUsersTrend = new Trend('get_users_duration');
const createUserTrend = new Trend('create_user_duration');

// ─── Test Configuration ───────────────────────────────────────────────────────
export const options = {
    stages: [
        { duration: '30s', target: 10  },   // ramp-up
        { duration: '1m',  target: 50  },   // hold at peak load
        { duration: '30s', target: 0   },   // ramp-down
    ],
    thresholds: {
        // P95 response time must be below 500ms
        http_req_duration:      ['p(95)<500'],
        // Custom trends per endpoint
        get_users_duration:     ['p(95)<400'],
        create_user_duration:   ['p(95)<600'],
        // Error rate must be below 1%
        errors:                 ['rate<0.01'],
        // All requests must complete without HTTP errors
        http_req_failed:        ['rate<0.01'],
    },
};

// ─── Environment Variables ───────────────────────────────────────────────────
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const API_KEY  = __ENV.API_KEY  || '';

const HEADERS = {
    'Content-Type': 'application/json',
    'Accept':       'application/json',
    ...(API_KEY ? { 'X-API-Key': API_KEY } : {}),
};

// ─── Virtual User Scenario ───────────────────────────────────────────────────
export default function () {
    // 1. GET /users
    const listRes = http.get(`${BASE_URL}/users?page=1&size=10`, { headers: HEADERS });
    getUsersTrend.add(listRes.timings.duration);
    const listOk = check(listRes, {
        'GET /users – status 200':      (r) => r.status === 200,
        'GET /users – body not empty':  (r) => r.body && r.body.length > 0,
        'GET /users – p95 < 400ms':     (r) => r.timings.duration < 400,
    });
    errorRate.add(!listOk);

    sleep(0.5);

    // 2. GET /users/{id}
    const getRes = http.get(`${BASE_URL}/users/1`, { headers: HEADERS });
    check(getRes, {
        'GET /users/1 – status 200 or 404': (r) => [200, 404].includes(r.status),
    });

    sleep(0.5);

    // 3. POST /users (write load)
    const payload = JSON.stringify({
        name:  `Load User ${__VU}-${__ITER}`,
        email: `load_${__VU}_${__ITER}_${Date.now()}@example.com`,
        role:  'user',
    });
    const createRes = http.post(`${BASE_URL}/users`, payload, { headers: HEADERS });
    createUserTrend.add(createRes.timings.duration);
    const createOk = check(createRes, {
        'POST /users – status 201 or 409': (r) => [201, 409].includes(r.status),
        'POST /users – p95 < 600ms':       (r) => r.timings.duration < 600,
    });
    errorRate.add(!createOk);

    sleep(1);
}

// ─── Setup / Teardown ────────────────────────────────────────────────────────
export function setup() {
    console.log(`Starting load test against: ${BASE_URL}`);
}

export function teardown(data) {
    console.log('Load test completed');
}
