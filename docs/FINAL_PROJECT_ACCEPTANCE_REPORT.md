# StockFlow — Final Project Acceptance Report

**Date:** 2026-12-30  
**Repository:** `2300032198/inventory-management` (`https://github.com/2300032198/inventory-management.git`)  
**Branch:** `main`  
**Overall Verdict:** **CONDITIONALLY COMPLETE**  
*(All core engineering, testing, observability, security hardening, Kafka scalability, transactional outbox hardening, failure recovery, and GitHub publication criteria PASSED live. Only explicitly documented production-only items — 30-minute soak test, multi-broker Kafka RF=3, Flyway V2 indexes at large scale, and real CA-signed TLS/HS256 retirement — remain as production cutover gates.)*

---

## 1. Executive Summary

StockFlow is a full-stack, microservices-based **Inventory Management & Procurement Platform** built with **Java 21**, **Spring Boot `3.4.12`**, **Spring Cloud `2024.0.3`**, **React + TypeScript + Vite**, **MySQL `8.4.13`**, **Apache Kafka `3.9.0` (KRaft)**, **Redis**, **Docker Compose**, and an integrated **Prometheus / Grafana / Tempo / Loki / Promtail / Alertmanager** observability stack.

## 2. Final Architecture & Microservices

| Service | Port | Database | Core Responsibility |
|---|---:|---|---|
| `discovery-server` | `8761` | — | Eureka service registry (DNS hostnames) |
| `api-gateway` | `8080` (host `18080`, mgmt `9081`) | — | Edge routing, JWT validation, Redis rate limiting, correlation IDs |
| `auth-service` | `8081` | `stockflow_auth` | RBAC, refresh-token rotation, persistent RSA-2048 JWKS |
| `product-service` | `8082` | `stockflow_product` | Hierarchical categories, SKU/barcode, image metadata |
| `supplier-service` | `8083` | `stockflow_supplier` | Supplier master data & lifecycle |
| `warehouse-service` | `8084` | `stockflow_warehouse` | 6-level warehouse hierarchy & canonical paths |
| `inventory-service` | `8085` | `stockflow_inventory` | Immutable ledger, balances (`DECIMAL(19,4)`), reservations, transfers, reconciliation, outbox |
| `purchase-order-service` | `8086` | `stockflow_po` | Requisitions, POs, approvals, GRNs, SQL-aggregated analytics, outbox |
| `notification-service` | `8087` | `stockflow_notification` | Idempotent consumer inbox (`concurrency=6/3`), preferences, ADMIN DLQ replay |

## 3. Completed Milestones

- **M1–M5:** Foundation, Identity, Product, Supplier, Warehouse, Inventory Engine, Procurement & Notification Platform — **COMPLETE**
- **M6 / M6.1:** DLQ Replay, Procurement Analytics, MySQL 8.4 Testcontainers, Prometheus & Grafana — **CLOSED (ACCEPTED)**
- **M7:** Structured JSON Logging, OpenTelemetry, Tempo, Loki, Promtail, Alertmanager — **COMPLETE (LIVE VERIFIED)**
- **M8 / M8.1:** Service JWTs, Persistent RSA-2048 JWKS, 6-Network Isolation, Read-Only Socket Proxy, Internal-Only Gateway Actuator (`9081`), Prod TLS Overlay — **COMPLETE (CORE LIVE VERIFIED)**
- **M9 / M9.1:** `k6` Framework, Multi-Network Eureka DNS Fix, SQL/JPQL Analytics Refactor, Before/After 15s Benchmarks — **COMPLETE (CORE LIVE VERIFIED)**
- **M9.2.1 (Published `39921b1`):** Explicit 6-topic multi-partition Kafka provisioning (`init-topics.sh` + `kafka-init`), 5-service producer tuning (`acks=all`, idempotent, `lz4`), `notification-service` consumer concurrency (`6` inv / `3` proc) + `ack-mode: record` + bounded retry before DLQ — **ACCEPTED & PUBLISHED**
- **M9.2.2:** Transactional Outbox `FOR UPDATE SKIP LOCKED` claiming (`inventory-service` & `purchase-order-service`), Micrometer gauges (`stockflow_outbox_pending_count`, `stockflow_outbox_failed_count`) & counters, Prometheus alert rules (`OutboxFailedEvents`, `OutboxBacklogGrowing`) — **COMPLETE (LIVE VERIFIED)**
- **M9.2.3 & M9.2.4:** MySQL `8.4` `EXPLAIN` plan capture on `stockflow_po` (existing indexes active; `V2` covering indexes rightly deferred for small dev dataset) + read-only DB invariant check (`negative_on_hand=0`, `over_reserved=0`, `0` duplicate `event_id` in `notification_consumer_inbox`) — **COMPLETE**
- **M9.2.6:** Controlled failure injection & restart recovery verified live — **COMPLETE**

## 4. Automated Test Results

| Suite | Result | Details |
|---|---|---|
| **Backend Maven Reactor (9 modules, OpenJDK 21)** | **PASS** | `BUILD SUCCESS` (`01:03 min`) — **51/51 tests passed**, `0` failures, `0` errors, `0` skipped (incl. `PurchaseOrderMySql84IntegrationTest`, `NotificationMySql84IntegrationTest`, `NotificationKafkaConsumerTest`) |
| **Frontend `typecheck` / `lint` / `test` / `build`** | **PASS** | `tsc --noEmit` exit `0`, `eslint src` exit `0`, **`11/11` files (`16/16` tests)** passed, `vite build` clean (`1.73s`) |
| **Docker Compose Validation** | **PASS** | `BASE_COMPOSE: VALID` and `PROD_TLS_OVERLAY: VALID` |

## 5. Live Infrastructure, Observability & Security Verification

- **Containers:** `19/19` running (`17/17` healthcheck-enabled containers `healthy` + `stockflow-promtail` and `stockflow-socket-proxy` `Up`).
- **Eureka:** `8/8` client applications `UP` using Docker DNS hostnames.
- **Prometheus:** `9/9` targets `UP`; **7** live alert rules loaded (`ServiceDown`, `HighHttp5xxRate`, `HighP95Latency`, `OutboxFailedEvents`, `OutboxBacklogGrowing`, `HighJvmHeapUsage`, `HikariPoolSaturation`); outbox gauges live (`pending=0`, `failed=0` on both `purchase-order-service` and `inventory-service`).
- **Kafka:** 6 explicit multi-partition topics provisioned (`inventory`: 6p, `product`/`supplier`/`warehouse`/`procurement`/`dlq`: 3p each); 1:1 partition assignment across all 9 `stockflow-notification-service` consumer threads.
- **Security (M8.1 preserved):** Persistent RSA-2048 JWKS `kid: sf-rsa-97a387919bb3` (`RS256`), public `GET /actuator/prometheus` returns `HTTP 404`, Promtail direct `docker.sock` mount `ABSENT`, `stockflow-gateway → mysql:3306` `GW_MYSQL_BLOCKED`.

## 6. Performance & Failure-Recovery Measurements

- **HTTP (`k6` 15s mixed read load, M9.1):**
  - `25 VUs`: avg `12.29ms → 10.72ms` (`-12.8%`), P95 `26.85ms → 24.16ms` (`-10.0%`), `114.45 req/s`, `0.00%` errors.
  - `50 VUs` (headroom): avg `9.76ms`, P95 `24.17ms`, `229.95 req/s`, `0.00%` errors (`3574/3574`).
- **Kafka (`kafka-producer-perf-test.sh`, 10k × 512B, `acks=all`, idempotent, `lz4`):**
  - `1 partition`: `25,575.45 rec/s` (`12.49 MB/s`), avg `155.47 ms`, P95 `194 ms`.
  - `6 partitions`: **`42,735.04 rec/s`** (`20.87 MB/s`, `+67.1%`), avg **`8.25 ms`** (`-94.7%`), P95 **`14 ms`**.
- **Controlled Restart MTTR (M9.2.6):**
  - `stockflow-kafka` restart → healthy in **`14.2 s`**; consumer group rebalanced with all 9 partition assignments.
  - `stockflow-gateway` restart → healthy in **`16.7 s`**.

## 7. Remaining Non-Blocking / Production-Only Items

1. **30-minute sustained soak test** (15s HTTP & 10k-msg Kafka benchmarks verified locally).
2. **Multi-broker Kafka cluster** (`RF=3`, `min.insync.replicas=2`) — local dev runs single-node KRaft (`RF=1`).
3. **Flyway `V2` analytics covering indexes** — defer until real data volume justifies write-amplification cost.
4. **Production PKI & `HS256` retirement** — real CA-signed MySQL TLS / Kafka `SASL_SSL` certs and final `RS256`-only verifier cutover remain isolated behind `docker-compose.prod-tls.yml`.

## 8. Git Publication History

- `e22fb0d` — Initial public release of StockFlow (M1–M9.1 + M9.2 planning)
- `39921b1` — `feat(m9.2.1): provision multi-partition Kafka topics, tune producers, and align consumer concurrency`
- Final commit — `feat(m9.2.2): add SKIP LOCKED outbox claiming, metrics, alerts, and final acceptance report` (pushed and verified on `origin/main`)
