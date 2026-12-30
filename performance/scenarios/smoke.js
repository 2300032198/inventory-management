import http from 'k6/http';
import { check, sleep } from 'k6';
import { CONFIG, THRESHOLDS } from '../config/env.js';
import { login, authHeaders } from '../helpers/auth.js';

export const options = {
  vus: Number(__ENV.VUS || 1),
  duration: __ENV.DURATION || '15s',
  thresholds: {
    http_req_duration: [`p(95)<${THRESHOLDS.readP95Ms}`],
    http_req_failed: [`rate<${THRESHOLDS.errorRateMax}`],
  },
};

export function setup() {
  return { token: login() };
}

export default function (data) {
  const hdrs = authHeaders(data.token);
  const r1 = http.get(`${CONFIG.baseUrl}/api/v1/products`, { headers: hdrs });
  const r2 = http.get(`${CONFIG.baseUrl}/api/v1/inventory/balances`, { headers: hdrs });
  const r3 = http.get(`${CONFIG.baseUrl}/api/v1/procurement/analytics`, { headers: hdrs });
  const r4 = http.get(`${CONFIG.baseUrl}/api/v1/notifications/unread-count`, { headers: hdrs });
  check(r1, { 'products 200': (r) => r.status === 200 });
  check(r2, { 'balances 200': (r) => r.status === 200 });
  check(r3, { 'analytics 200': (r) => r.status === 200 });
  check(r4, { 'unread 200': (r) => r.status === 200 });
  sleep(0.5);
}
