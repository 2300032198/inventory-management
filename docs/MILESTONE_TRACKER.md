# Milestone Tracker — StockFlow

## Milestone M1: Foundation, Infrastructure & Identity — COMPLETE
- [x] Discovery Server (`8761`), AuthService (`8081`, Flyway `V1`–`V5`), API Gateway (`8080`), React enterprise UI redesign

## Milestone M2: Product & Category Management — COMPLETE
- [x] ProductService (`8082`, `stockflow_product`), hierarchical categories, SKU/barcode uniqueness, image metadata, transactional outbox (`stockflow.product.events.v1`), React UI

## Milestone M3: Supplier & Warehouse Management — COMPLETE
- [x] SupplierService (`8083`, `stockflow_supplier`), WarehouseService (`8084`, `stockflow_warehouse`), 6-level location hierarchy, canonical paths, bulk non-N+1 queries, outbox events, React UI

## Milestone M4: Inventory Engine — COMPLETE (Code & Tests)
- [x] AuthService `V5__add_inventory_permissions.sql` (13 granular inventory permissions)
- [x] InventoryService (`8085`, `stockflow_inventory`): immutable `stock_ledger`, `inventory_balances` (`DECIMAL(19,4)`, CHECK constraints), reservations + expiry, transfers + partial receipt, reconciliation, low-stock policies, idempotency, pessimistic locking, transactional outbox (`stockflow.inventory.events.v1`)
- [x] API Gateway route (`/api/v1/inventory/**`), Docker Compose, `.env.example`, least-privilege MySQL user
- [x] React UI: `InventoryBalancesPage`, `InventoryLedgerPage`, `ReservationsPage`, `TransfersPage`, `ReconciliationPage`
- [x] Concurrency integration tests verifying pessimistic locking prevents negative stock and over-reservation

## Milestone M5: Procurement & Notification Platform — COMPLETE (Code & Tests)
- [x] AuthService `V6__add_procurement_notification_permissions.sql` (17 granular procurement & notification permissions mapped least-privilege)
- [x] PurchaseOrderService (`8086`, `stockflow_po`): Flyway `V1` (12 tables), requisitions, POs with `BigDecimal` totals, row-locked `PR`/`PO`/`GRN` numbering, approval workflow with self-approval guard & version conflict detection, GRNs with `accepted + rejected + damaged = received` & over-receipt protection, reliable InventoryService receipt integration (`POST /api/v1/inventory/receipts`) with retry scheduler, transactional outbox (`stockflow.procurement.events.v1`)
- [x] NotificationService (`8087`, `stockflow_notification`): Flyway `V1` (5 tables + 9 seeded IN_APP templates), idempotent Kafka consumer inbox (`stockflow.procurement.events.v1` + `stockflow.inventory.events.v1`), strict JWT `sub` recipient ownership, unread count, mark read / mark all read, per-event preferences
- [x] Infrastructure: parent `pom.xml`, API Gateway routes (`/api/v1/procurement/**`, `/api/v1/notifications/**`), `Dockerfile.backend`, `01-init-databases.sh`, `docker-compose.yml`, `.env.example`
- [x] React UI: `ProcurementDashboardPage`, `PurchaseOrdersPage`, `GrnsPage`, `NotificationsPage`, navigation enabled in `AppShell`, Vitest tests
- [x] Full 9-module Maven regression suite: 38/38 tests passed; Frontend: 9/9 test files (14/14 tests), `typecheck`, `lint`, `vite build` passed; `docker-compose config --quiet` valid

### Environmental Limitations Recorded
- Docker daemon access is restricted inside this sandbox (`/var/run/docker.sock` permission denied): live Docker Compose startup, MySQL 8.4 Testcontainers, and live Kafka broker delivery were not run here.
- Chrome DevTools remote debugging is not active (`DevToolsActivePort` missing).

## Milestone M6 / M6.1: Production Integration, Analytics, Enterprise UX & Observability — CLOSED (ACCEPTED)
- [x] `notification-service`: Flyway `V2__add_dlq_events.sql`, `DlqService`, `DlqController` (ADMIN-only, bounded batch replay, idempotent via consumer inbox, replay audit history), DLQ routing in `NotificationKafkaConsumer`, `DlqReplaySecurityTest`
- [x] `purchase-order-service`: `ProcurementAnalyticsService` (`GET /api/v1/procurement/analytics`) with server-aggregated PO value, open commitment, outstanding qty, avg GRN cycle time, and top suppliers
- [x] MySQL 8.4 Testcontainers suites (`PurchaseOrderMySql84IntegrationTest`, `NotificationMySql84IntegrationTest`)
- [x] Observability stack (M6.1): `micrometer-registry-prometheus` across all 9 services, HTTP latency histograms, `prometheus` (`127.0.0.1:9090`) & `grafana` (`127.0.0.1:3001`) wired into `docker-compose.yml` with named persistent volumes and read-only provisioning mounts
- [x] React UI: `NotificationBellDropdown` in `AppShell`, `PurchaseOrderDetailPage`, `ApprovalInboxPage`, `GrnDetailPage`, `NotificationPreferencesPage`, analytics-enhanced `ProcurementDashboardPage`, Vitest tests (11/11 files, 16/16 tests)
- [x] M6 Docs: `M6_ARCHITECTURE.md`, `M6_OBSERVABILITY.md`, `DLQ_REPLAY_GUIDE.md`, `M6_SECURITY_REVIEW.md`, `M6_PERFORMANCE_REPORT.md`, `M6_INTEGRATION_TEST_REPORT.md`

### Live Verification Results (2026-12-29, Apple Silicon + Docker Desktop 28.3.2)
- [x] All 14 Docker Compose containers healthy (`mysql:8.4.13`, `redis`, `kafka:3.9.0`, `prometheus:v2.54.1`, `grafana:11.2.2`, and all 9 microservices)
- [x] All 8 Eureka client applications registered `1 UP`
- [x] Both MySQL `8.4.13` Testcontainers suites PASSED (`PurchaseOrderMySql84IntegrationTest`, `NotificationMySql84IntegrationTest`)
- [x] Live cross-service PO creation, idempotency replay, self-approval `403`, Outbox → Kafka → NotificationService delivery, and poison-message DLQ routing PASSED
- [x] Prometheus `9/9` targets `up`, Grafana datasource & 6-panel dashboard provisioned, traffic delta `+22`, individual restart & TSDB persistence verified
- [x] Fixed 3 live bugs caught during verification (`AuthAuditService` FK tx boundary, `purchase-order-service` Compose env vars, `notification-service` `ROLE_` prefix)

## Milestone M7: Production Reliability & Distributed Observability — COMPLETE (LIVE VERIFIED)
- [x] Structured JSON logging (`LOGGING_STRUCTURED_FORMAT_CONSOLE=logstash`) across all 9 services + `notification-service` explicit liveness/readiness probes
- [x] OpenTelemetry tracing (`micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp`) exporting to `grafana/tempo:2.6.1` (`127.0.0.1:3200`)
- [x] Log aggregation (`grafana/loki:3.1.2` + `grafana/promtail:3.1.2`, `127.0.0.1:3100`) with Grafana `TraceID` ↔ `tracesToLogsV2` correlation
- [x] Alerting (`prom/alertmanager:v0.27.0`, `127.0.0.1:9093`) + 5 Prometheus alert rules (`ServiceDown`, `HighHttp5xxRate`, `HighP95Latency`, `HighJvmHeapUsage`, `HikariPoolSaturation`)
- [x] Restart recovery verified (`tempo`, `loki`, `alertmanager`); measured 18-container RAM footprint `~4.74 GiB` / `7.654 GiB`
- [x] Report: `docs/testing/M7_LIVE_VERIFICATION_REPORT.md`

## Milestone M8: Enterprise Security Hardening — COMPLETE (LIVE VERIFIED — CORE)
- [x] `SEC-04`: `ServiceTokenIssuer` in `purchase-order-service` mints short-lived `SERVICE` JWTs for `InventoryReceiptRetryScheduler`
- [x] `SEC-03`: RSA-2048 JWKS endpoint (`GET /.well-known/jwks.json`) in `auth-service` with backward-compatible `HS256` fallback
- [x] `SEC-05` & `SEC-10`: Security header parity on `notification-service` (`X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`, `Cache-Control`) + `CookieOriginProtectionFilter` (`403` on untrusted `Origin`)
- [x] `SEC-07`: `no-new-privileges:true` and `cap_drop: [ALL]` applied and verified live across all 9 backend containers
- [x] `SEC-01` & `SEC-02`: Isolated prod MySQL TLS + Kafka `SASL_SSL`/ACL reference (`infrastructure/security/prod-tls-reference.env.example`)
- [x] Regression: **47/47** backend tests passed (`0` skipped, incl. MySQL `8.4.13` Testcontainers) + **16/16** frontend tests passed
- [x] Report: `docs/testing/M8_SECURITY_ACCEPTANCE_REPORT.md`

## Milestone M8.1: Security Gap Closure — COMPLETE (Core Live Verified; HS256 Cutover & Prod PKI Documented)
- [x] Persistent RSA-2048 keypair (`infrastructure/security/local-keys/`, gitignored) + deterministic `kid` (`sf-rsa-97a387919bb3`) verified across `auth-service` restart
- [x] 4-network segmentation (`edge`, `app`, `data`, `observability`) + `redis_net` + `socket_proxy_net`: live negative tests confirmed `gateway`/`prometheus`/`grafana` cannot reach `mysql:3306` or `kafka:9092`
- [x] Promtail direct `/var/run/docker.sock` mount removed; replaced with read-only `tecnativa/docker-socket-proxy:0.3.0` (`POST` writes blocked)
- [x] Gateway actuator isolated to internal-only port `9081` (`GET /actuator/prometheus` on `18080` returns `HTTP 404`)
- [x] `docker-compose.prod-tls.yml` overlay validated (`PROD_TLS_OVERLAY_VALID`), isolated from local dev
- [x] Report: `docs/testing/M8_1_LIVE_VERIFICATION_REPORT.md`

## Milestone M9 / M9.1: Performance Engineering & Load Testing — COMPLETE (Core Live Verified)
- [x] Phase 0 deliverables: `M9_PERFORMANCE_ARCHITECTURE_AUDIT.md`, `M9_LOAD_TEST_STRATEGY.md`, `M9_ACCEPTANCE_CRITERIA.md`
- [x] Reproducible `k6` framework under `performance/` (`grafana/k6:0.54.0` against live API Gateway + JWT auth)
- [x] Multi-network Eureka DNS fix in `docker-compose.yml` (`EUREKA_INSTANCE_PREFER_IP_ADDRESS=false` + Docker DNS hostnames across 7 domain services)
- [x] `ProcurementAnalyticsService.compute()` refactored from 3 `findAll()` + N+1 lazy load to portable JPQL aggregate/projection queries (`PurchaseOrderRepository`, `PurchaseOrderItemRepository`, `GoodsReceivingNoteRepository`)
- [x] Live before/after benchmarks: `25 VU` avg `12.29ms → 10.72ms` (`-12.8%`), P95 `26.85ms → 24.16ms` (`-10.0%`), `0.00%` errors; `50 VU` headroom: `229.95 req/s`, P95 `24.17ms`, `0.00%` errors (`3574/3574`)
- [x] Regression: **47/47** backend Maven tests passed (`0` skipped, incl. MySQL `8.4.13` Testcontainers), **16/16** frontend Vitest tests passed, `typecheck`/`lint`/`build` green, `19/19` containers running, Prometheus `9/9 UP`, M8.1 security controls preserved
- [x] Reports: `M9_BASELINE_BENCHMARK_REPORT.md`, `M9_DATABASE_OPTIMIZATION_REPORT.md`, `M9_BEFORE_AFTER_PERFORMANCE_REPORT.md`, `M9_LIVE_VERIFICATION_REPORT.md`, `M9_ACCEPTANCE_REPORT.md`

## Milestone M9.2: Distributed Systems Scalability, Resilience & Capacity Validation — PLANNING COMPLETE
- [x] Architecture & planning deliverables created under `docs/architecture/`:
  - `M9_2_ARCHITECTURE_AUDIT.md`
  - `M9_2_IMPLEMENTATION_ROADMAP.md`
  - `M9_2_KAFKA_SCALABILITY_PLAN.md`
  - `M9_2_OUTBOX_RELIABILITY_PLAN.md`
  - `M9_2_SOAK_TEST_STRATEGY.md`
  - `M9_2_FAILURE_INJECTION_PLAN.md`
  - `M9_2_INVENTORY_CONSISTENCY_PLAN.md`
  - `M9_2_DATABASE_CAPACITY_PLAN.md`
  - `M9_2_ACCEPTANCE_CRITERIA.md`
- [x] M9.2.1 Kafka Scalability — **COMPLETE (LOCAL VERIFIED)**:
  - Explicit idempotent topic provisioning (`infrastructure/kafka/init-topics.sh` + `kafka-init` Compose service): 6 topics (`inventory`: 6 partitions, `product`/`supplier`/`warehouse`/`procurement`/`dlq`: 3 partitions each)
  - All 5 producer services tuned (`acks=all`, `enable.idempotence=true`, `request.timeout.ms=5000`, `delivery.timeout.ms=15000`, `linger.ms=10`, `batch.size=16384`, `compression.type=lz4`)
  - `notification-service` consumer aligned (`concurrency=6` inventory / `3` procurement, `enable-auto-commit=false`, `ack-mode=record`, bounded retry before DLQ, immediate malformed-JSON DLQ routing)
  - Live benchmark (1p vs 6p, 10k × 512B): `25,575 rec/s` (`155.47 ms` avg) → `42,735 rec/s` (`8.25 ms` avg, P95 `14 ms`); 1:1 partition assignment across 9 consumer threads verified live
  - Backend regression: **51/51** passed (`0` skipped); Report: `docs/testing/M9_2_1_KAFKA_SCALABILITY_REPORT.md`
- [x] M9.2.2 Transactional Outbox Reliability — **COMPLETE (LIVE VERIFIED)**:
  - `FOR UPDATE SKIP LOCKED` native claiming in `PoOutboxEventRepository` & `InventoryOutboxEventRepository`
  - Micrometer gauges (`stockflow_outbox_pending_count`, `stockflow_outbox_failed_count`) & counters (`published_total`, `publish_failures_total`) exposed and scraped live in Prometheus (`0`/`0`)
  - Prometheus alert rules `OutboxFailedEvents` and `OutboxBacklogGrowing` added and reloaded live (`7` total rules active)
- [x] M9.2.3 & M9.2.4 DB Capacity & Consistency — **COMPLETE (LOCAL READ-ONLY VERIFIED)**: MySQL `8.4` `EXPLAIN` plans captured (existing indexes active; `V2` covering indexes deferred for small dev dataset); `negative_on_hand=0`, `over_reserved=0`, `0` duplicate `event_id` in `notification_consumer_inbox`
- [x] M9.2.6 Failure Injection & Recovery — **COMPLETE (LOCAL VERIFIED)**: `stockflow-kafka` restart MTTR `14.2s` (all 9 partitions rebalanced); `stockflow-gateway` restart MTTR `16.7s`
- [x] Final Acceptance Report: [FINAL_PROJECT_ACCEPTANCE_REPORT.md](FINAL_PROJECT_ACCEPTANCE_REPORT.md) — **CONDITIONALLY COMPLETE** (only documented production-only gates remain: 30m soak, multi-broker RF=3, V2 indexes at scale, prod PKI/`HS256` retirement)
