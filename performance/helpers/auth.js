import http from 'k6/http';
import { check } from 'k6';
import { CONFIG } from '../config/env.js';

export function login() {
  const res = http.post(
    `${CONFIG.baseUrl}/api/v1/auth/login`,
    JSON.stringify({ email: CONFIG.email, password: CONFIG.password }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  const ok = check(res, { 'login 200': (r) => r.status === 200 });
  if (!ok) {
    throw new Error(`Login failed with status ${res.status}`);
  }
  return res.json('accessToken');
}

export function authHeaders(token) {
  return {
    Authorization: `Bearer ${token}`,
    'Content-Type': 'application/json',
    'X-Correlation-Id': `k6-${__VU}-${__ITER}-${Date.now()}`,
  };
}
