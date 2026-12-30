# StockFlow M8 Security Architecture Audit
**Status:** Read-Only Phase 0 Audit & Blueprint (no source, Compose, DB, or container changes)  
**Baseline:** M7 Complete & Live Verified (18/18 containers, Java 21, Spring Boot `3.4.12`, MySQL `8.4.13`, Kafka `3.9.0` KRaft)

## 1. Security Posture Summary
StockFlow already implements strong application-layer fundamentals:
- **Zero raw SQL / native queries** found across all 9 backend services (`NO_RAW_SQL_FOUND`).
- **Zero XSS sinks** (`dangerouslySetInnerHTML`, `innerHTML`, `eval`) found in `frontend/src`.
- **In-memory access tokens only** in React (`frontend/src/api/client.ts:6`); refresh token uses `HttpOnly` cookie with server-side rotation & family revocation on replay.
- **Non-root container user** (`USER stockflow`) in `infrastructure/docker/Dockerfile.backend:32`.
- **Header spoofing protection** in `api-gateway/JwtAuthGlobalFilter.java` (strips client-supplied `X-User-*` headers).
- **Least-privilege DB users** per microservice in `infrastructure/mysql/01-init-databases.sh`.
- **Monitoring ports bound to `127.0.0.1` only**; `/actuator/prometheus` is not routed through the API Gateway.

## 2. Confirmed Risks & Hardening Findings
| ID | Component | Evidence | Severity | Exploitability | Impact | Remediation | Verification |
|---|---|---|---|---|---|---|---|
| **SEC-01** | Kafka KRaft & inter-service messaging | No `SASL`/`SSL`/`security.protocol` configured in `docker-compose.yml` or service `application.yml` (`PLAINTEXT://:9092`) | **High** (CVSS ~7.4 in shared nets) | Internal network only | Spoofed/tampered procurement or inventory events | Enable SASL_SSL + ACLs (or mTLS) for prod profile; sign/verify event envelopes | Kafka auth test rejecting unauthenticated producer |
| **SEC-02** | MySQL JDBC connections | `useSSL=false&allowPublicKeyRetrieval=true` in all 7 service `application.yml` and `docker-compose.yml` | **Medium** (CVSS ~5.9) | Internal Docker bridge only | Passive traffic sniffing on shared host/network | Enable `sslMode=VERIFY_IDENTITY` in `application-prod.yml` with managed CA cert | Verify encrypted TLS session in MySQL `performance_schema` |
| **SEC-03** | Symmetric JWT signing (`HS256`) | Single shared `JWT_SECRET` used across AuthService, Gateway, and all 7 domain services | **Medium** (CVSS ~6.5) | Requires secret compromise | Any compromised service could mint `ROLE_ADMIN` tokens | Migrate to asymmetric **RS256/EdDSA** with JWKS endpoint on AuthService | Negative test rejecting forged tokens signed by non-Auth key |
| **SEC-04** | Service-to-service trust | `purchase-order-service` calls internal services with forwarded user JWT; `InventoryReceiptRetryScheduler` calls `inventory-service` with `null` bearer token | **High** (CVSS ~7.5) | Functional + security gap | Scheduled retries fail `401` when `inventory-dispatch-enabled=true` on protected `inventory-service` | Add dedicated OAuth2 client-credentials / service JWT or mTLS for background dispatchers | Live scheduled GRN retry test against `inventory-service` |
| **SEC-05** | `notification-service` security headers | `SecurityConfig.java` lacks explicit `frameOptions(deny)` / HSTS / CSP parity present in the other 6 servlet services | **Low** (CVSS ~3.7) | Low (API only) | Inconsistent browser defense-in-depth | Match `SecurityConfig` headers with other services | MockMvc header assertion test |
| **SEC-06** | `promtail` Docker socket mount | `docker-compose.yml` mounts `/var/run/docker.sock:/var/run/docker.sock:ro` into `stockflow-promtail` | **Medium** (CVSS ~6.0) | Container breakout risk | Read-only socket still exposes container metadata/inspect | Restrict via Docker socket proxy (read-only allowlist) or mount `/var/lib/docker/containers` read-only | Inspect container mounts & caps |
| **SEC-07** | Container hardening flags | No `cap_drop: [ALL]`, `no-new-privileges: true`, or `read_only: true` in `docker-compose.yml` | **Medium** (CVSS ~5.3) | Defense-in-depth | Broader kernel attack surface on container compromise | Add `security_opt: [no-new-privileges:true]` and `cap_drop: [ALL]` on app services | Compose inspect & runtime smoke test |
| **SEC-08** | Automated SCA / CVE scanning | No Maven `dependency-check` / Trivy CI gate configured | **Medium** | Unknown transitive CVEs | Unpatched CVEs in Java/npm deps | Add Trivy container scan + `npm audit` + OWASP dependency check to CI | CI report with zero Critical/High unmitigated CVEs |
| **SEC-09** | Single flat Docker network | All 18 containers share `stockflow-network` | **Medium** | Lateral movement | Compromised edge/monitoring container can reach MySQL directly | Split into `edge`, `app`, `data`, and `observability` networks | Verify Gateway cannot reach `mysql:3306` directly |
| **SEC-10** | `auth-service` CSRF on cookie refresh | `csrf().disable()` on `/api/v1/auth/refresh` (relies on `SameSite=Lax` cookie) | **Low-Medium** | Cross-site GET/POST edge cases | Refresh token rotation CSRF risk in cross-site browser setups | Validate `Origin`/`Referer` header or add double-submit CSRF token on cookie endpoints | MockMvc test rejecting foreign `Origin` on `/refresh` |
