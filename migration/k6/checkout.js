// Lecture 18.5: the ShopLite checkout journey in k6, twin of shoplite.migration.CheckoutK6TwinSimulation.
// Run: k6 run -e SHOPLITE_URL=http://localhost:8080 migration/k6/checkout.js
import http from 'k6/http';
import { check, group, sleep } from 'k6';
import exec from 'k6/execution';

const BASE = __ENV.SHOPLITE_URL || 'http://localhost:8080';
const JSON_HEADERS = { 'Content-Type': 'application/json', Accept: 'application/json' };

export const options = {
  scenarios: {
    shoppers: {
      // Open model: 1 new shopper per second for 30 s, like constantUsersPerSec(1).during(30)
      executor: 'constant-arrival-rate',
      rate: 1,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 5,
      maxVUs: 20,
    },
  },
  // The pass marks: k6 exits with a non-zero code when one is crossed
  thresholds: {
    'http_req_duration{name:Checkout}': ['p(95)<800'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  // One account per shopper: iteration 0 -> user0001, like session.userId() in Gatling
  const username = 'user' + String(exec.scenario.iterationInTest + 1).padStart(4, '0');

  const login = http.post(`${BASE}/api/auth/login`,
    JSON.stringify({ username: username, password: 'shoplite' }),
    { headers: JSON_HEADERS, tags: { name: 'API login' } });
  if (!check(login, { 'login 200': (r) => r.status === 200 })) {
    return; // like exitHereIfFailed()
  }
  const auth = { ...JSON_HEADERS, Authorization: `Bearer ${login.json('accessToken')}` };

  const search = http.get(`${BASE}/api/products?q=shoe`, { headers: JSON_HEADERS, tags: { name: 'Search products' } });
  const productId = search.json('content.0.id');
  sleep(1 + Math.random()); // read the results for 1 to 2 s
  http.get(`${BASE}/api/products/${productId}`, { headers: JSON_HEADERS, tags: { name: 'Product details' } });

  group('Buy', function () {
    const cart = http.post(`${BASE}/api/cart/items`,
      JSON.stringify({ productId: productId, quantity: 1 }),
      { headers: auth, tags: { name: 'Add to cart' } });
    sleep(1); // look at the cart
    const order = http.post(`${BASE}/api/checkout`,
      JSON.stringify({ cartId: cart.json('cartId') }),
      { headers: auth, tags: { name: 'Checkout' } });
    check(order, { 'checkout 201': (r) => r.status === 201 });
    const placed = http.get(`${BASE}/api/orders/${order.json('orderId')}`, { headers: auth, tags: { name: 'Get order' } });
    check(placed, { 'order PLACED': (r) => r.json('status') === 'PLACED' });
  });
}
