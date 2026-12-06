import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Trend } from 'k6/metrics';
import exec from 'k6/execution';

const BASE_URL = (__ENV.BASE_URL || '').replace(/\/+$/, '');
const TOKEN = __ENV.ACCESS_TOKEN;
const RUN_ID = __ENV.RUN_ID || 'WEEK-R01';

if (!BASE_URL || !TOKEN) {
    throw new Error('BASE_URL y ACCESS_TOKEN son obligatorios');
}

const acceptanceTime = new Trend('order_acceptance_ms', true);
const completionTime = new Trend('order_completion_ms', true);
const processingTime = new Trend('order_processing_ms', true);
const recoveryTime = new Trend('order_recovery_ms', true);

const accepted = new Counter('orders_accepted');
const completed = new Counter('orders_completed');
const recovered = new Counter('orders_recovered');
const failed = new Counter('orders_failed');
const throttled = new Counter('requests_throttled');

const days = [
    { name: 'lunes', orders: 10 },
    { name: 'martes', orders: 20 },
    { name: 'miercoles', orders: 30 },
    { name: 'jueves', orders: 20 },
    { name: 'viernes', orders: 50 },
    { name: 'sabado', orders: 100 },
    { name: 'domingo', orders: 70 }
];

const scenarios = {};

days.forEach((day, index) => {
    scenarios[day.name] = {
        executor: 'constant-arrival-rate',
        rate: day.orders,
        timeUnit: '1m',
        duration: '1m',
        startTime: `${index * 60}s`,
        preAllocatedVUs: 10,
        maxVUs: 30,
        gracefulStop: '150s',
        tags: {
            day: day.name
        }
    };
});

export const options = {
    scenarios: scenarios,

    thresholds: {
        orders_accepted: ['count==300'],
        orders_completed: ['count==300'],
        orders_recovered: ['count==300'],
        orders_failed: ['count==0'],
        requests_throttled: ['count==0'],
        dropped_iterations: ['count==0'],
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
    Authorization: `Bearer ${TOKEN}`
};

function requestParams(name) {
    return {
        headers: headers,
        timeout: '30s',
        tags: {
            name: name
        }
    };
}

function registerResponse(response) {
    if (response.status === 429) {
        throttled.add(1);
    }
}

function failOrder(day, reason, orderId = null) {
    failed.add(1);

    console.error(JSON.stringify({
        runId: RUN_ID,
        day: day,
        orderId: orderId,
        result: 'FAILED',
        reason: reason
    }));
}

export default function () {

    const day = exec.scenario.name;
    const iteration = exec.scenario.iterationInTest;

    failed.add(0);
    throttled.add(0);

    const payload = JSON.stringify({
        customerId: `WEEK-${day}-${iteration}`,
        productId: `P${String(iteration % 10 + 1).padStart(3, '0')}`,
        quantity: iteration % 5 + 1
    });

    const startedAt = Date.now();

    const createResponse = http.post(
        `${BASE_URL}/orders`,
        payload,
        requestParams('POST /orders')
    );

    registerResponse(createResponse);

    acceptanceTime.add(createResponse.timings.duration);

    const isAccepted = check(createResponse, {
        'order accepted with HTTP 202': r => r.status === 202
    });

    if (!isAccepted) {
        failOrder(day, `HTTP ${createResponse.status}`);
        return;
    }

    accepted.add(1);

    const acceptedAt = Date.now();

    let orderId;

    try {
        orderId = createResponse.json('orderId');
    } catch (error) {
        failOrder(day, 'Invalid creation response');
        return;
    }

    if (!orderId) {
        failOrder(day, 'Missing orderId');
        return;
    }

    console.log(JSON.stringify({
        runId: RUN_ID,
        day: day,
        orderId: orderId,
        result: 'ACCEPTED',
        acceptanceMs: createResponse.timings.duration
    }));

    sleep(1 + Math.random() * 2);

    while (Date.now() - acceptedAt < 120000) {

        const response = http.get(
            `${BASE_URL}/orders/${orderId}`,
            requestParams('GET /orders/{id}')
        );

        registerResponse(response);

        if (response.status === 200) {

            let status;

            try {
                status = response.json('status');
            } catch (error) {
                failOrder(day, 'Invalid query response', orderId);
                return;
            }

            if (status === 'COMPLETED') {

                const completedAt = Date.now();

                completionTime.add(completedAt - startedAt);
                processingTime.add(completedAt - acceptedAt);

                completed.add(1);

                const recoveryResponse = http.get(
                    `${BASE_URL}/orders/${orderId}`,
                    requestParams('GET /orders/{id} recovery')
                );

                registerResponse(recoveryResponse);
                recoveryTime.add(recoveryResponse.timings.duration);

                const isRecovered = check(recoveryResponse, {
                    'order recoverable': r => r.status === 200,
                    'orderId matches': r => r.status === 200 && r.json('orderId') === orderId,
                    'order remains completed': r => r.status === 200 && r.json('status') === 'COMPLETED',
                    'order version is 2': r => r.status === 200 && r.json('version') === 2
                });

                if (!isRecovered) {
                    failOrder(day, 'Recovery validation failed', orderId);
                    return;
                }

                recovered.add(1);

                console.log(JSON.stringify({
                    runId: RUN_ID,
                    day: day,
                    orderId: orderId,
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

    failOrder(day, 'Completion timeout', orderId);
}

export function handleSummary(data) {
    return {
        [`performance/results/${RUN_ID}-summary.json`]:
            JSON.stringify(data, null, 2)
    };
}