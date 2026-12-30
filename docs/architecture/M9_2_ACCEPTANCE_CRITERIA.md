# StockFlow M9.2 — Acceptance Criteria

M9.2 will be declared **ACCEPTED** only when every criterion below passes with live evidence (no fabricated results):

| ID | Area | Acceptance Criterion |
|---|---|---|
| **AC-1** | Kafka Scalability | All 5 `stockflow.*.events.v1` topics explicitly provisioned with multi-partition counts; producer idempotence enabled; consumer lag exposed in Prometheus and verified draining to `0` under load. |
| **AC-2** | Outbox Reliability | `FOR UPDATE SKIP LOCKED` batch polling verified with concurrent publishers; zero lost events; pending-count & oldest-age Prometheus metrics and alert rules live. |
| **AC-3** | Database Capacity | `EXPLAIN ANALYZE` captured on realistic seeded row counts; Flyway `V2` covering indexes either proven beneficial and applied or formally deferred with evidence. |
| **AC-4** | Inventory Consistency | Concurrent live write/reservation/GRN burst passes with zero negative stock, zero over-reservation, zero over-receipt, and exact `SUM(stock_ledger) == on_hand` reconciliation. |
| **AC-5** | 30-Minute Soak Test | `performance/scenarios/soak.js` completes 30m at `25 VUs` with error rate `< 0.5%`, P95 `< 150ms`, P99 `< 300ms`, zero OOM/restarts, and flat steady-state JVM heap. |
| **AC-6** | Failure Injection | Kafka, Redis, MySQL pause, consumer restart, gateway restart, and domain service restart scenarios recover cleanly with zero data corruption and documented MTTR. |
| **AC-7** | Regression & Security | Full 9-module Maven suite + frontend suite green; all M8.1 security controls preserved (persistent JWKS, network isolation, socket proxy, internal-only gateway actuator). |
| **AC-8** | Production Security Cutover (Separate Gate) | Real CA-signed MySQL TLS certificates, Kafka `SASL_SSL` broker certs, and final `RS256` cutover / `HS256` retirement across all 8 verifiers validated in a dedicated staging/prod environment. |
