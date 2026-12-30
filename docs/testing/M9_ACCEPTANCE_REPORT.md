# StockFlow M9.1 — Acceptance Report

**Date:** 2026-12-29  
**Overall Verdict:** **ACCEPTED (Core M9.1 Complete; Production-Scale Items Honestly Deferred)**

## Acceptance Criteria Matrix

| Criterion | Status | Evidence |
|---|---|---|
| Reproducible `k6` framework under `performance/` | **PASS** | `config/env.js`, `helpers/auth.js`, `scenarios/smoke.js`, `scenarios/load.js`, `README.md` |
| Live baseline benchmarks captured (1, 10, 25 VUs) | **PASS** | `M9_BASELINE_BENCHMARK_REPORT.md` (`0.00%` failed across all runs) |
| Eureka multi-network DNS discovery fix | **PASS** | All 8 apps registered `UP` by Docker DNS hostname; resolved `HTTP 502` on segmented networks |
| `ProcurementAnalyticsService.compute()` SQL/JPQL refactor | **PASS** | Zero `findAll()`, zero N+1, typed enum params, exact DTO & rounding preserved; verified on H2 & MySQL `8.4.13` |
| Before/after benchmarks + 50 VU headroom test | **PASS** | `25 VU`: avg `-12.8%`, P95 `-10.0%` (`24.16ms`); `50 VU`: `229.95 req/s`, P95 `24.17ms`, `0.00%` errors |
| Full 9-module backend Maven regression (OpenJDK 21) | **PASS** | **47/47** passed, `0` failures, `0` errors, `0` skipped |
| Frontend regression (`typecheck`, `lint`, `test`, `build`) | **PASS** | `11/11` files (`16/16` tests), build green |
| M8.1 security controls preserved live | **PASS** | JWKS `sf-rsa-97a387919bb3`, public actuator `404`, Promtail socket absent, `gateway→mysql` blocked, Prometheus `9/9 UP` |
| No destructive volume/data/Git operations | **PASS** | All existing volumes preserved; no Git staging/commits/pushes; no secrets printed |

## Deferred / Not Run (Explicitly Documented)

| Item | Status | Reason / Next Step |
|---|---|---|
| Multi-partition Kafka topic reconfiguration (`3+` partitions) | **DEFERRED** | Local broker is single-node KRaft with only `__consumer_offsets`; configure explicit topic partitions in production IaC/Helm before high-throughput event testing. |
| 30-minute sustained soak test | **NOT RUN** | Requires extended run window; 15s load tiers (`1`, `10`, `25`, `50` VUs) verified stability and latency budget. |
| Analytics covering indexes (`Flyway V2`) | **DEFERRED** | Add once production-scale row counts justify index maintenance overhead; `V1` left untouched. |
| Production PKI / `HS256` retirement / TLS overlay live run | **DEFERRED** | Isolated in `docker-compose.prod-tls.yml` per M8.1; requires real production certificates and cutover window. |

## Deliverables Created

- `docs/testing/M9_BASELINE_BENCHMARK_REPORT.md`
- `docs/testing/M9_DATABASE_OPTIMIZATION_REPORT.md`
- `docs/testing/M9_BEFORE_AFTER_PERFORMANCE_REPORT.md`
- `docs/testing/M9_LIVE_VERIFICATION_REPORT.md`
- `docs/testing/M9_ACCEPTANCE_REPORT.md`
- Updated `docs/MILESTONE_TRACKER.md`
