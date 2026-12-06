import http from 'k6/http';
import {check, sleep} from 'k6';
import {Trend, Counter} from 'k6/metrics';

const acceptanceTime = new Trend('order_acceptance_ms', true);
const completionTime = new Trend('order_completion_ms', true);

const acceptedOrders = new Counter('orders_accepted');
const completedOrders = new Counter('orders_completed');
const failedOrders = new Counter('orders_failed');

export const options = {
    vus: 1,
    iterations: 1,

    thresholds: {
        checks: ['rate==1'],
        orders_failed: ['count==0'],
        orders_completed: ['count==1']
    },

    summaryTrendStats: [
        'avg',
        'min',
        'med',
        'max',
        'p(50)',
        'p(95)'
    ]
};

const BASE_URL = __ENV.BASE_URL;
const TOKEN = __ENV.ACCESS_TOKEN;

export default function () {

    if (!BASE_URL || !TOKEN) {
        throw new Error(
            'BASE_URL and ACCESS_TOKEN are required'
        );
    }

    const params = {
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${TOKEN}`
        },
        timeout: '30s'
    };

    const payload = JSON.stringify({
        customerId: 'K6-C001',
        productId: 'K6-P001',
        quantity: 2
    });

    // Create order
    const startTime = Date.now();

    const createResponse = http.post(
        `${BASE_URL}/orders`,
        payload,
        params
    );

    acceptanceTime.add(createResponse.timings.duration);

    const accepted = check(createResponse, {
        'Order accepted (202)': (r) => r.status === 202
    });

    if (!accepted) {
        failedOrders.add(1);
        console.error(`Create failed: ${createResponse.status}`);
        return;
    }

    acceptedOrders.add(1);

    const orderId = createResponse.json('orderId');
    const acceptedAt = Date.now();

    if (!orderId) {
        failedOrders.add(1);
        return;
    }

    console.log(`Order accepted: ${orderId}`);

    // Poll order status
    const timeoutMs = 60000;

    while (Date.now() - acceptedAt < timeoutMs) {

        const response = http.get(
            `${BASE_URL}/orders/${orderId}`,
            params
        );

        const recovered = check(response, {
            'Order recoverable (200)': (r) => r.status === 200
        });

        if (recovered) {

            const status = response.json('status');

            if (status === 'COMPLETED') {

                const elapsed = Date.now() - startTime;

                completionTime.add(elapsed);
                completedOrders.add(1);
                failedOrders.add(0);

                console.log(`Order completed: ${orderId}`);
                console.log(`Completion time: ${elapsed} ms`);

                return;
            }
        }

        sleep(1);
    }

    failedOrders.add(1);

    console.error(`Order completion timeout: ${orderId}`);
}