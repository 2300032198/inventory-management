# StockFlow M8 Acceptance Criteria

1. `InventoryReceiptRetryScheduler` authenticates with a least-privilege service identity and succeeds live against `inventory-service` (zero `401`).
2. `auth-service` signs JWTs with an asymmetric private key; domain services validate strictly via public key/JWKS and reject forged HS256/self-signed tokens.
3. All 7 servlet `SecurityConfig` classes emit consistent security headers (`X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`).
4. Cookie-based `/api/v1/auth/refresh` and `/logout` reject unauthorized cross-origin `Origin` headers.
5. All StockFlow app containers run with `no-new-privileges: true` and `cap_drop: [ALL]` without breaking health checks.
6. Network segmentation prevents `api-gateway` from opening TCP connections directly to `mysql:3306`.
7. `promtail` no longer requires unrestricted `/var/run/docker.sock` access.
8. Trivy & `npm audit` scans run cleanly with documented triage of zero Critical/High unmitigated CVEs.
9. All 9 backend Maven modules (incl. MySQL 8.4 Testcontainers) and frontend `typecheck`/`lint`/`test`/`build` pass with zero weakened tests.
