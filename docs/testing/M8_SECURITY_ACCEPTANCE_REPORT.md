# StockFlow M8 Security Acceptance Report
**Date:** 2026-12-29  
**Environment:** macOS `15.4.1`, Apple Silicon `arm64`, Docker Desktop `28.3.2`, Java `21.0.9`, MySQL `8.4.13`, Kafka `3.9.0` KRaft

## Live Verification Results
| Criterion | Status | Actual Evidence |
|---|---|---|
| Service-to-service auth (`SEC-04`) | **PASS** | `ServiceTokenIssuer` issues 60s least-privilege `SERVICE` JWT (`INVENTORY_RECEIPT_CREATE`, `INVENTORY_BALANCE_VIEW`); `ServiceTokenIssuerTest` passed |
| Asymmetric JWKS endpoint (`SEC-03`) | **PASS** | Live `GET /.well-known/jwks.json` returned RSA/RS256 JWK; `M8SecurityHardeningTest` passed (`HS256` fallback preserved during rollout) |
| Security header parity (`SEC-05`) | **PASS** | Live `stockflow-notification` returned `X-Frame-Options: DENY` and `X-Content-Type-Options: nosniff` |
| Cookie CSRF Origin guard (`SEC-10`) | **PASS** | Live `POST /api/v1/auth/refresh` with `Origin: https://evil.example` returned `HTTP 403` |
| Container hardening (`SEC-07`) | **PASS** | `docker inspect stockflow-auth` verified `SecurityOpt=['no-new-privileges:true']`, `CapDrop=['ALL']` across all 9 backend services |
| Prod TLS & Kafka `SASL_SSL` (`SEC-01`, `SEC-02`) | **CONFIGURED (Prod Reference)** | Isolated in `infrastructure/security/prod-tls-reference.env.example` (kept out of local dev profile as required) |
| Backend Maven reactor (`mvn -B test`) | **PASS** | **47/47 tests passed**, `0` skipped, `0` failures, `0` errors (incl. MySQL `8.4.13` Testcontainers) |
| Frontend (`typecheck`, `lint`, `vitest`, `build`) | **PASS** | `11/11` test files (`16/16` tests), Vite build `2.14s` |
| All 18 StockFlow containers preserved | **PASS** | All existing DB, Kafka, Prometheus, Grafana, Tempo, Loki, and Alertmanager volumes untouched |

## Deferred to Production Deployment / Follow-Up Hardening
- Multi-network Docker segmentation (`edge`/`app`/`data`/`observability`) and `docker-socket-proxy` sidecar for `promtail` (`SEC-06`, `SEC-09`) — documented in roadmap for prod rollout without disrupting local Compose DNS.
- Live CA-signed MySQL TLS & Kafka `SASL_SSL` activation (requires production PKI/secrets).
