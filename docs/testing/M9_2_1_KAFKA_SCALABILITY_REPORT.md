# StockFlow M9.2.1 — Kafka Scalability Implementation & Acceptance Report

**Date:** 2026-12-30  
**Baseline Commit:** `e22fb0d1a2165a0355f657f8385427ab5472f97b` (`main`)  
**Verdict:** **ACCEPTED (Local Single-Broker KRaft Scope; Multi-Broker Prod Replication Deferred)**

---

## 1. Root Cause Found in Phase 0 Audit

`docker-compose.yml` intentionally sets `KAFKA_AUTO_CREATE_TOPICS_ENABLE: "false"`, **but no topic-provisioning script or init service existed**. As a result, `stockflow-kafka` only contained `__consumer_offsets`, meaning any outbox event published to application topics would fail with `UNKNOWN_TOPIC_OR_PARTITION`.

Additionally:
- `infrastructure/kafka/topics.md` contained stale topic names (`stockflow.po.events.v1` instead of `stockflow.procurement.events.v1`).
- `notification-service` ran with default consumer `concurrency=1` (unable to exploit multi-partition topics), default auto-commit behavior, and zero transient retries before routing to DLQ.
- Producer configs lacked explicit `request.timeout.ms`, `delivery.timeout.ms`, `linger.ms`, `batch.size`, and `compression.type`.

---

## 2. Changes Implemented

| Area | File(s) | Change |
|---|---|---|
| **Topic Provisioning** | `infrastructure/kafka/init-topics.sh`, `docker-compose.yml` (`kafka-init`), `infrastructure/kafka/topics.md` | Idempotent `--create --if-not-exists` provisioning of all 6 explicit topics with retention policies and configurable replication factor/partition counts. |
| **Producer Reliability & Batching** | `application.yml` in `product-service`, `supplier-service`, `warehouse-service`, `inventory-service`, `purchase-order-service` | Kept `acks: all`, `retries: 3`, `enable.idempotence: true`, `max.in.flight.requests.per.connection: 5`; added env-overridable `request.timeout.ms: 5000`, `delivery.timeout.ms: 15000`, `linger.ms: 10`, `batch.size: 16384`, `compression.type: lz4`. |
| **Consumer Concurrency & Retry/DLQ** | `notification-service/src/main/resources/application.yml`, `NotificationKafkaConsumer.java` | Set `enable-auto-commit: false`, `ack-mode: record`, `max-poll-records: 50`, `inventory-concurrency: 6`, `procurement-concurrency: 3`. Reads `RECEIVED_TOPIC`/`RECEIVED_PARTITION`/`OFFSET` headers; routes malformed JSON immediately to DLQ; applies bounded linear-backoff retries (default 3) for transient failures before DLQ. |
| **Unit Tests** | `NotificationKafkaConsumerTest.java` | 4 new unit tests covering happy path, malformed JSON immediate DLQ, transient retry recovery, and retry exhaustion → DLQ. |

---

## 3. Live Kafka Verification Evidence

### A. Explicit Multi-Partition Topics (`stockflow-kafka-init` exit `0`)

| Topic | Partitions | RF | Retention | Live Consumer Assignment |
|---|---:|---:|---|---|
| `stockflow.product.events.v1` | `3` | `1` | `7d` (`604800000` ms) | Future consumers |
| `stockflow.supplier.events.v1` | `3` | `1` | `7d` | Future consumers |
| `stockflow.warehouse.events.v1` | `3` | `1` | `7d` | Future consumers |
| `stockflow.inventory.events.v1` | `6` | `1` | `7d` | `stockflow-notification-service` (`6` threads, 1:1) |
| `stockflow.procurement.events.v1` | `3` | `1` | `7d` | `stockflow-notification-service` (`3` threads, 1:1) |
| `stockflow.notifications.dlq` | `3` | `1` | `30d` (`2592000000` ms) | ADMIN replay |

### B. Live Consumer Group Assignment (`stockflow-notification-service`)
All **9** subscribed partitions (`6` inventory + `3` procurement) mapped 1:1 across `consumer-stockflow-notification-service-1` through `-9`.

### C. 1-Partition vs 6-Partition Producer Benchmark (`kafka-producer-perf-test.sh`)
Workload: `10,000` records × `512` bytes, `acks=all`, `enable.idempotence=true`, `max.in.flight.requests.per.connection=5`, `compression.type=lz4`, `linger.ms=10`, `batch.size=16384`, disposable topics deleted after run.

| Topology | Throughput | MB/sec | Avg | P50 | P95 | P99 | P99.9 | Max |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| **1 partition** (`perf.stockflow.1p`) | `25,575.45 rec/s` | `12.49 MB/s` | `155.47 ms` | `157 ms` | `194 ms` | `196 ms` | `197 ms` | `252.00 ms` |
| **6 partitions** (`perf.stockflow.6p`) | **`42,735.04 rec/s`** (+67.1%) | **`20.87 MB/s`** | **`8.25 ms`** (-94.7%) | **`8 ms`** | **`14 ms`** | **`16 ms`** | **`17 ms`** | **`160.00 ms`** |

> **Caveat:** These are short local single-broker KRaft measurements on Apple Silicon macOS (not guaranteed multi-broker production capacity).

### D. Container Resource Snapshot
- `stockflow-kafka`: `3.89% CPU`, `441.6 MiB / 7.654 GiB`
- `stockflow-notification`: `3.83% CPU`, `445.2 MiB / 7.654 GiB`

---

## 4. Regression & Configuration Checks

- **Backend Maven reactor (9 modules, OpenJDK 21):** `BUILD SUCCESS` (`01:04 min`) — **51/51 tests passed** (`47` baseline + `4` new `NotificationKafkaConsumerTest` tests), `0` failures, `0` errors, `0` skipped, including both MySQL `8.4.13` Testcontainers suites.
- **Docker Compose:** `BASE_COMPOSE: VALID` and `PROD_TLS_OVERLAY: VALID` (`docker compose config --quiet`).
- **Eureka:** `NOTIFICATION-SERVICE` registered `UP` (`notification-service`).
- **Git state:** Uncommitted working tree changes only (no commit, push, or deploy performed).

---

## 5. Limitations & Deferred Items

- Local Kafka runs as a **single-broker KRaft node** (`KAFKA_REPLICATION_FACTOR=1`); multi-broker RF=3 / `min.insync.replicas=2` belongs in production cluster IaC.
- Live chaos tests (broker stop/start under active outbox backlog, consumer termination mid-batch) are scoped for **M9.2.2 / M9.2.6**.
- Outbox `FOR UPDATE SKIP LOCKED`, batch metrics, and pending-age alerts are scoped for **M9.2.2** (not started).
