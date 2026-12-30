import http from 'k6/http';
import { check, sleep } from 'k6';
import { CONFIG } from '../config/env.js';
import { login, authHeaders } from '../helpers/auth.js';

export const options = {
  vus: Number(__ENV.VUS || 10),
  duration: __ENV.DURATION || '20s',
  thresholds: {
    http_req_duration: ['p(95)<250'],
  },
};

export function setup() {
  return { token: login() };
}

export default function (data) {
  const hdrs = authHeaders(data.token);
  const endpoints = [
    '/api/v1/products',
    '/api/v1/suppliers',
    '/api/v1/warehouses',
    '/api/v1/inventory/balances',
    '/api/v1/procurement/summary',
    '/api/v1/procurement/analytics',
    '/api/v1/notifications/unread-count',
  ];
  const ep = endpoints[Math.floor(Math.random() * endpoints.length)];
  const res = http.get(`${CONFIG.baseUrl}${ep}`, { headers: hdrs });
  check(res, { 'status 200 or 429': (r) => r.status === 200 || r.status === 429 });
  sleep(0.2);
}
