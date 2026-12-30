# StockFlow M9.2.1 — Final Verification & Publication Record

**Date:** 2026-12-30  
**Branch:** `main`  
**Previous HEAD:** `e22fb0d1a2165a0355f657f8385427ab5472f97b`  
**Remote:** `https://github.com/2300032198/inventory-management.git`

## Verification Matrix

| Check | Command / Method | Result |
|---|---|---|
| Full 9-module Maven reactor (OpenJDK 21) | `mvn -B -f backend/pom.xml test` | **PASS** — `51/51` tests (`0` failures, `0` errors, `0` skipped, `01:04 min`) |
| New consumer unit tests | `NotificationKafkaConsumerTest` | **PASS** — `4/4` (valid path, malformed JSON immediate DLQ, transient retry recovery, retry exhaustion → DLQ) |
| MySQL `8.4.13` Testcontainers | `PurchaseOrderMySql84IntegrationTest`, `NotificationMySql84IntegrationTest` | **PASS** (included in `51/51`) |
| Docker Compose validation | `docker compose config --quiet` (base + `prod-tls` overlay) | **PASS** (`BASE_COMPOSE: VALID`, `PROD_TLS_OVERLAY: VALID`) |
| Live topic provisioning | `docker compose up kafka-init` | **PASS** — 6 explicit topics (`inventory`: 6p, `product`/`supplier`/`warehouse`/`procurement`/`dlq`: 3p each) |
| Live consumer group assignment | `kafka-consumer-groups.sh --describe --group stockflow-notification-service` | **PASS** — 1:1 assignment across all 9 partitions |
| Live 1p vs 6p producer benchmark | `kafka-producer-perf-test.sh` (10k × 512B, `acks=all`, idempotent, `lz4`) | **PASS** — 1p: `25,575.45 rec/s` (`155.47 ms` avg); 6p: `42,735.04 rec/s` (`8.25 ms` avg, P95 `14 ms`) |
| Eureka registration | `GET /eureka/apps/NOTIFICATION-SERVICE` | **PASS** — `UP` (`notification-service`) |
| Staged-diff secret scan | Regex check on `git diff --cached` | **PASS** — `CLEAN` |

## Notes
- Detailed report: `docs/testing/M9_2_1_KAFKA_SCALABILITY_REPORT.md`.
- Remote publication commit SHA is verified via `git ls-remote origin main` immediately after push.
