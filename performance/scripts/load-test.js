import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Counter, Rate } from 'k6/metrics';

// Configuration
const BASE_URL = (__ENV.BASE_URL || '').replace(/\/+$/, '');
const TOKEN = __ENV.ACCESS_TOKEN;
const USERS = Number(__ENV.USERS || 1);
const RUN_ID = __ENV.RUN_ID || `run-${Date.now()}`;
const TIMEOUT_MS = 120000;

if (!BASE_URL || !TOKEN) {
    throw new Error('BASE_URL and ACCESS_TOKEN are required');
}

if (![1, 10, 50].includes(USERS)) {
    throw new Error('USERS must be 1, 10 or 50');
}

// Custom metrics
const acceptanceTime = new Trend('order_acceptance_ms', true);
const completionTime = new Trend('order_completion_ms', true);
const processingTime = new Trend('order_processing_ms', true);
const recoveryTime = new Trend('order_recovery_ms', true);

const acceptedOrders = new Counter('orders_accepted');
const completedOrders = new Counter('orders_completed');
const recoveredOrders = new Counter('orders_recovered');
const failedOrders = new Counter('orders_failed');
const throttledRequests = new Counter('requests_throttled');

const acceptanceRate = new Rate('order_acceptance_rate');
const completionRate = new Rate('order_completion_rate');

export const options = {
    scenarios: {
        concurrent_orders: {
            executor: 'per-vu-iterations',
            vus: USERS,
            iterations: 1,
            maxDuration: '4m'
        }
    },

    thresholds: {
        orders_accepted: [`count==${USERS}`],
        orders_completed: [`count==${USERS}`],
        orders_recovered: [`count==${USERS}`],
        orders_failed: ['count==0'],
        order_acceptance_rate: ['rate==1'],
        order_completion_rate: ['rate==1'],
        http_req_failed: ['rate==0'],
        checks: ['rate==1']
    },

    summaryTrendStats: [
        'avg',
        'min',
        'med',
        'max',
        'p(50)',
        'p(95)',
        'count'
    ]
};

const headers = {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${TOKEN}`
};

function requestParams(name) {
    return {
        headers,
        timeout: '30s',
        tags: { name }
    };
}

function registerResponse(response) {
    if (response.status === 429) {
        throttledRequests.add(1);
    }
}

function failOrder(reason, orderId = null) {
    failedOrders.add(1);
    completionRate.add(false);

    console.error(JSON.stringify({
        runId: RUN_ID,
        vu: __VU,
        orderId,
        result: 'FAILED',
        reason
    }));
}

export default function () {

    failedOrders.add(0);
    throttledRequests.add(0);

    const payload = JSON.stringify({
        customerId: `K6-${RUN_ID}-${__VU}`,
        productId: 'K6-P001',
        quantity: 2
    });

    const startedAt = Date.now();

    // 1. Create order
    const createResponse = http.post(
        `${BASE_URL}/orders`,
        payload,
        requestParams('POST /orders')
    );

    registerResponse(createResponse);

    acceptanceTime.add(createResponse.timings.duration);

    const accepted = check(createResponse, {
        'Order accepted (202)': r => r.status === 202
    });

    acceptanceRate.add(accepted);

    if (!accepted) {
        failOrder(`HTTP ${createResponse.status}`);
        return;
    }

    acceptedOrders.add(1);

    const acceptedAt = Date.now();

    let orderId;

    try {
        orderId = createResponse.json('orderId');
    } catch (_) {
        failOrder('Invalid response body');
        return;
    }

    if (!orderId) {
        failOrder('Missing orderId');
        return;
    }

    console.log(JSON.stringify({
        runId: RUN_ID,
        vu: __VU,
        orderId,
        result: 'ACCEPTED',
        acceptanceMs: createResponse.timings.duration
    }));

    // 2. Poll until COMPLETED
    // Random delay reduces synchronized polling.
    sleep(1 + Math.random() * 2);

    while (Date.now() - acceptedAt < TIMEOUT_MS) {

        const response = http.get(
            `${BASE_URL}/orders/${orderId}`,
            requestParams('GET /orders/{id}')
        );

        registerResponse(response);

        if (response.status === 200) {

            const status = response.json('status');

            if (status === 'COMPLETED') {

                const completedAt = Date.now();

                completionTime.add(completedAt - startedAt);
                processingTime.add(completedAt - acceptedAt);

                completedOrders.add(1);

                // 3. Independent recovery verification
                const recoveryResponse = http.get(
                    `${BASE_URL}/orders/${orderId}`,
                    requestParams('GET recovery')
                );

                registerResponse(recoveryResponse);

                recoveryTime.add(
                    recoveryResponse.timings.duration
                );

                const recovered = check(recoveryResponse, {
                    'Order recoverable (200)':
                        r => r.status === 200,

                    'Order identifier matches':
                        r => r.status === 200 &&
                            r.json('orderId') === orderId,

                    'Order remains COMPLETED':
                        r => r.status === 200 &&
                            r.json('status') === 'COMPLETED',

                    'Order version is 2':
                        r => r.status === 200 &&
                            r.json('version') === 2
                });

                if (!recovered) {
                    failOrder('Recovery verification failed', orderId);
                    return;
                }

                recoveredOrders.add(1);
                completionRate.add(true);

                console.log(JSON.stringify({
                    runId: RUN_ID,
                    vu: __VU,
                    orderId,
                    result: 'COMPLETED',
                    acceptanceMs: createResponse.timings.duration,
                    completionMs: completedAt - startedAt,
                    processingMs: completedAt - acceptedAt,
                    recovered: true
                }));

                return;
            }
        }

        sleep(2 + Math.random());
    }

    failOrder('Completion timeout', orderId);
}

// Export summary automatically
export function handleSummary(data) {

    return {
        [`performance/results/${RUN_ID}-summary.json`]:
            JSON.stringify(data, null, 2)
    };
}