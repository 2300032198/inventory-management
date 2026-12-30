# Inventory Management — StockFlow

**StockFlow** is an enterprise-oriented **Inventory Management & Procurement Platform** built with **Java 21**, **Spring Boot 3.4.12** microservices, **React + TypeScript + Vite**, **MySQL 8.4**, **Apache Kafka (KRaft)**, **Redis**, **Docker Compose**, and an integrated **observability, security, and k6 performance engineering stack**.

---

## 1. Business Problem

Growing warehouse and procurement operations frequently suffer from oversold inventory, race conditions during concurrent stock adjustments, un-audited manual edits, fragmented supplier/purchase-order workflows, and weak operational visibility. StockFlow models these domains as independently owned Spring Boot microservices with:

- An **immutable stock ledger** and pessimistic locking to prevent negative stock and over-reservation.
- **Role- and permission-based procurement workflows** (requisitions, POs, independent approval guard, partial/full GRNs).
- **Reliable asynchronous event delivery** via transactional outbox, Apache Kafka, idempotent consumer inbox, and ADMIN-gated DLQ replay.
- **End-to-end observability** (metrics, traces, structured logs, alerting) and **defense-in-depth security** (persistent RSA-2048 JWKS, network segmentation, non-root hardened containers, socket-proxied log collection).

---

## 2. Architecture Overview

```mermaid
flowchart TB
    UI["React + TypeScript + Vite UI"] --> GW["API Gateway (:8080 / host :18080)"]
    GW --> EUREKA["Discovery Server / Eureka (:8761)"]
    GW --> REDIS["Redis (Rate Limiting)"]

    GW --> AUTH["Auth Service (:8081)"]
    GW --> PROD["Product Service (:8082)"]
    GW --> SUP["Supplier Service (:8083)"]
    GW --> WH["Warehouse Service (:8084)"]
    GW --> INV["Inventory Service (:8085)"]
    GW --> PO["Purchase Order Service (:8086)"]
    GW --> NOTIF["Notification Service (:8087)"]

    PO -->|"POST /api/v1/inventory/receipts\n(Service JWT)"| INV

    AUTH --> DB_AUTH[("stockflow_auth")]
    PROD --> DB_PROD[("stockflow_product")]
    SUP --> DB_SUP[("stockflow_supplier")]
    WH --> DB_WH[("stockflow_warehouse")]
    INV --> DB_INV[("stockflow_inventory")]
    PO --> DB_PO[("stockflow_po")]
    NOTIF --> DB_NOTIF[("stockflow_notification")]

    PROD & SUP & WH & INV & PO -->|"Transactional Outbox"| KAFKA["Apache Kafka 3.9 (KRaft)"]
    KAFKA --> NOTIF

    subgraph OBS["Observability Stack (Localhost-Bound)"]
        PROM["Prometheus (:9090)"]
        GRAF["Grafana (:3001)"]
        TEMPO["Tempo (:3200)"]
        LOKI["Loki (:3100)"]
        PTAIL["Promtail + Socket Proxy"]
        AM["Alertmanager (:9093)"]
    end

    PROM --> GRAF
    TEMPO --> GRAF
    LOKI --> GRAF
    PTAIL --> LOKI
    PROM --> AM
```

---

## 3. Core Platform Capabilities

- **Identity & RBAC (`auth-service`)**: Registration, login, JWT access tokens, `HttpOnly` refresh-token rotation with replay protection, persistent RSA-2048 JWKS (`/.well-known/jwks.json`), and granular permission seeds (`Flyway V1–V6`).
- **Catalog Management (`product-service`)**: Hierarchical categories with cycle protection, SKU/barcode uniqueness, product search/filtering, and image metadata abstraction.
- **Supplier & Warehouse Management (`supplier-service`, `warehouse-service`)**: Supplier master data and 6-level warehouse location hierarchy with canonical paths and non-N+1 bulk lookups.
- **Inventory Engine (`inventory-service`)**: Immutable `stock_ledger`, `inventory_balances` (`DECIMAL(19,4)` with SQL CHECK constraints), reservations with expiry, transfers with partial receipt, reconciliation, low-stock policies, idempotency, and pessimistic locking.
- **Procurement & Receiving (`purchase-order-service`)**: Purchase requisitions, POs with server-authoritative `BigDecimal` totals, row-locked `PR`/`PO`/`GRN` sequences, independent approval workflow (self-approval blocked), GRNs with quantity invariant checks, retry-scheduled InventoryService receipt sync, and **SQL/JPQL-aggregated procurement analytics**.
- **Notifications & DLQ (`notification-service`)**: Idempotent Kafka consumer inbox, strict JWT `sub` recipient isolation, unread count, mark read / mark all read, per-event preferences, and ADMIN-only bounded DLQ replay with audit history.

---

## 4. Microservices Matrix

| Service | Internal Port | Database (MySQL 8.4) | Responsibility |
|---|---:|---|---|
| `discovery-server` | `8761` | — | Netflix Eureka service registry |
| `api-gateway` | `8080` (mgmt `9081`) | — | Edge routing, JWT validation, Redis rate limiting, correlation IDs |
| `auth-service` | `8081` | `stockflow_auth` | Users, roles, permissions, refresh rotation, RSA-2048 JWKS |
| `product-service` | `8082` | `stockflow_product` | Categories, products, SKU/barcode, image metadata |
| `supplier-service` | `8083` | `stockflow_supplier` | Suppliers, contacts, lead times, statuses |
| `warehouse-service` | `8084` | `stockflow_warehouse` | Warehouses, zones, aisles, racks, shelves, bins |
| `inventory-service` | `8085` | `stockflow_inventory` | Immutable ledger, balances, reservations, transfers, reconciliation |
| `purchase-order-service` | `8086` | `stockflow_po` | Requisitions, POs, approvals, GRNs, procurement analytics |
| `notification-service` | `8087` | `stockflow_notification` | Templates, inbox notifications, preferences, DLQ replay |

---

## 5. Technology Stack

- **Backend**: Java 21, Spring Boot `3.4.12`, Spring Cloud `2024.0.3`, Spring Security, Spring Data JPA / Hibernate, Spring Cloud Gateway, Netflix Eureka, Flyway, Maven multi-module reactor
- **Frontend**: React, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query, React Hook Form, Zod, Axios
- **Data & Messaging**: MySQL `8.4`, Apache Kafka `3.9` (KRaft), Redis
- **Observability**: Micrometer Prometheus, OpenTelemetry, Tempo `2.6.1`, Loki `3.1.2`, Promtail `3.1.2`, Alertmanager `v0.27.0`, Grafana `11.2.2`
- **Testing & Performance**: JUnit 5, Mockito, Spring Boot Test, Testcontainers (MySQL 8.4), Vitest, React Testing Library, `k6` (`grafana/k6:0.54.0`)

---

## 6. Security Engineering (M8 & M8.1)

- **Asymmetric JWKS & Service Tokens**: Persistent RSA-2048 keypair mounted from gitignored `infrastructure/security/local-keys/` with deterministic SHA-256 `kid` (`sf-rsa-97a387919bb3`) across restarts; backward-compatible `HS256` fallback documented for phased retirement. `ServiceTokenIssuer` mints short-lived (60s) least-privilege `SERVICE` JWTs for `InventoryReceiptRetryScheduler`.
- **Network Segmentation**: Six Docker networks isolate traffic (`edge`, `app`, internal `data`, internal `redis_net`, `observability`, internal `socket_proxy_net`). Verified live: `stockflow-gateway` cannot reach `mysql:3306`.
- **Hardened Containers & Actuator Isolation**: `no-new-privileges:true` and `cap_drop: [ALL]` on all 9 backend services. `api-gateway` management endpoints live exclusively on internal port `9081` (public `GET /actuator/prometheus` returns `HTTP 404`).
- **Socket-Free Promtail**: Direct `/var/run/docker.sock` mount removed; replaced by read-only `tecnativa/docker-socket-proxy:0.3.0`.
- **Security Headers & CSRF Defense**: Aligned security headers (`X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`, `Cache-Control`) and `CookieOriginProtectionFilter` (`403` on untrusted `Origin`).
- **Production TLS Overlay**: Isolated `docker-compose.prod-tls.yml` and `infrastructure/security/prod-tls-reference.env.example` validated independently from local dev.

---

## 7. Performance Engineering & k6 Benchmark Results (M9.1)

`ProcurementAnalyticsService.compute()` (`GET /api/v1/procurement/analytics`) was refactored from three in-memory `findAll()` calls + N+1 lazy loading to portable JPQL aggregate and interface projection queries across `PurchaseOrderRepository`, `PurchaseOrderItemRepository`, and `GoodsReceivingNoteRepository`.

Additionally, all 7 domain services register in Eureka with explicit Docker DNS hostnames (`EUREKA_INSTANCE_PREFER_IP_ADDRESS=false`) to eliminate multi-network IP routing `502` errors across segmented Docker networks.

### Reported 15-Second Benchmark Measurements

Executed via `grafana/k6:0.54.0` (`performance/scenarios/load.js`, 7 authenticated read endpoints incl. `/api/v1/procurement/analytics`) through the live API Gateway on Apple Silicon macOS / Docker Desktop `28.3.2`:

| Load | RPS | Average latency | P95 |
|---|---:|---:|---:|
| 10 VUs before | 44.87 | 16.81 ms | 25.49 ms |
| 10 VUs after | 45.32 | 14.94 ms | 29.79 ms |
| 25 VUs before | 114.08 | 12.29 ms | 26.85 ms |
| 25 VUs after | 114.45 | 10.72 ms | 24.16 ms |
| 50 VUs after | 229.95 | 9.76 ms | 24.17 ms |

> **Important:** These are reported **15-second local benchmark measurements** against a small development dataset with `0.00%` failed requests across all runs. They are **not** guaranteed sustained production capacity.

See detailed reports in [M9_BASELINE_BENCHMARK_REPORT.md](docs/testing/M9_BASELINE_BENCHMARK_REPORT.md), [M9_DATABASE_OPTIMIZATION_REPORT.md](docs/testing/M9_DATABASE_OPTIMIZATION_REPORT.md), and [M9_BEFORE_AFTER_PERFORMANCE_REPORT.md](docs/testing/M9_BEFORE_AFTER_PERFORMANCE_REPORT.md).

---

## 8. Repository Structure

```text
stockflow/
├── backend/                  # Maven parent POM + 9 Spring Boot microservices
│   ├── discovery-server/
│   ├── api-gateway/
│   ├── auth-service/
│   ├── product-service/
│   ├── supplier-service/
│   ├── warehouse-service/
│   ├── inventory-service/
│   ├── purchase-order-service/
│   └── notification-service/
├── frontend/                 # React + TypeScript + Vite application
├── infrastructure/
│   ├── docker/               # Shared multi-stage backend Dockerfile
│   ├── kafka/                # Topic documentation
│   ├── monitoring/           # Prometheus, Grafana, Tempo, Loki, Promtail, Alertmanager
│   ├── mysql/                # Least-privilege database bootstrap script
│   ├── redis/                # Redis notes
│   └── security/             # Prod TLS env reference (local-keys/ is gitignored)
├── performance/              # k6 load & smoke testing suite
├── docs/                     # Architecture, ADRs, API/DB specs, test & milestone reports
├── scripts/                  # Helper scripts
├── docker-compose.yml        # Local full-stack Compose definition
├── docker-compose.prod-tls.yml
└── .env.example              # Safe environment variable template
```

---

## 9. Local Setup & Running

### Prerequisites
- Docker Desktop (4+ CPUs, 6–8 GB RAM recommended for the full 19-container stack)
- Java 21 (OpenJDK 21) & Maven 3.9+ (for local backend builds/tests)
- Node.js 20+ & npm (for local frontend builds/tests)

### 1. Configure Environment
```bash
cp .env.example .env
# Populate local-only passwords and keys in .env (never commit .env).
```
Generate a local RSA-2048 keypair under `infrastructure/security/local-keys/` (gitignored):
```bash
mkdir -p infrastructure/security/local-keys
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out infrastructure/security/local-keys/jwt-private.pem
openssl rsa -pubout -in infrastructure/security/local-keys/jwt-private.pem -out infrastructure/security/local-keys/jwt-public.pem
chmod 600 infrastructure/security/local-keys/jwt-private.pem
```

### 2. Validate & Start Docker Compose
```bash
docker compose config --quiet
docker compose up -d --build
```
Localhost endpoints (defaults from `.env.example`):
- API Gateway: `http://127.0.0.1:18080`
- Eureka Dashboard: `http://127.0.0.1:8761`
- Grafana: `http://127.0.0.1:3001`
- Prometheus: `http://127.0.0.1:9090`
- Tempo: `http://127.0.0.1:3200`
- Loki: `http://127.0.0.1:3100`
- Alertmanager: `http://127.0.0.1:9093`

### 3. Run the Frontend
```bash
cd frontend
npm install
npm run dev
```

---

## 10. Testing

### Backend (All 9 Modules + MySQL 8.4 Testcontainers)
```bash
mvn -B -f backend/pom.xml test
```
Verified baseline: **47/47 tests passed**, `0` failures, `0` errors, `0` skipped.

### Frontend
```bash
cd frontend
npm run typecheck
npm run lint
npm run test -- --run
npm run build
```
Verified baseline: **11/11 test files (16/16 tests passed)**, typecheck/lint/build green.

### Performance (`k6`)
See [performance/README.md](performance/README.md):
```bash
set -a && source .env && set +a
docker run --rm -i --add-host=host.docker.internal:host-gateway \
  -e BASE_URL=http://host.docker.internal:18080 \
  -e SF_EMAIL="$INITIAL_ADMIN_EMAIL" \
  -e SF_PASSWORD="$INITIAL_ADMIN_PASSWORD" \
  -e VUS=25 -e DURATION=15s \
  -v "$(pwd)/performance:/performance:ro" \
  grafana/k6:0.54.0 run /performance/scenarios/load.js
```

---

## 11. Documentation Index

- **Architecture & Design**: [SYSTEM_ARCHITECTURE.md](docs/architecture/SYSTEM_ARCHITECTURE.md), [MICROSERVICES_DESIGN.md](docs/architecture/MICROSERVICES_DESIGN.md), [DATABASE_DESIGN.md](docs/database/DATABASE_DESIGN.md), [API_DESIGN.md](docs/api/API_DESIGN.md), [SECURITY_DESIGN.md](docs/architecture/SECURITY_DESIGN.md)
- **ADRs**: [docs/adr/](docs/adr/)
- **Operations**: [DEVELOPMENT_GUIDE.md](docs/DEVELOPMENT_GUIDE.md), [DLQ_REPLAY_GUIDE.md](docs/DLQ_REPLAY_GUIDE.md), [M6_OBSERVABILITY.md](docs/M6_OBSERVABILITY.md)
- **Verification & Benchmarks**: [docs/testing/](docs/testing/)
- **Milestone Tracker**: [MILESTONE_TRACKER.md](docs/MILESTONE_TRACKER.md)

---

## 12. Troubleshooting

- **Port `8080` or `3000` already in use**: `.env.example` maps the Gateway to `18080` and Grafana to `3001` by default. Adjust `GATEWAY_PORT` and `GRAFANA_PORT` in `.env` if needed.
- **Testcontainers fails to start**: Ensure Docker Desktop is running and accessible on your machine.
- **macOS multiple JDK versions**: Set `JAVA_HOME` explicitly to OpenJDK 21 before running Maven.
- **Gateway returns `502` after network edits**: Confirm all domain services set `EUREKA_INSTANCE_PREFER_IP_ADDRESS=false` and explicit `EUREKA_INSTANCE_HOSTNAME`.

---

## 13. Milestone Progression

- **M1–M5**: Foundation, Identity, Product, Supplier, Warehouse, Inventory Engine, Procurement & Notification Platform — **COMPLETE**
- **M6 / M6.1**: DLQ Replay, Procurement Analytics, MySQL 8.4 Testcontainers, Prometheus & Grafana — **CLOSED (ACCEPTED)**
- **M7**: Structured JSON Logging, OpenTelemetry, Tempo, Loki, Promtail, Alertmanager — **COMPLETE (LIVE VERIFIED)**
- **M8 / M8.1**: Service JWTs, Persistent RSA-2048 JWKS, 6-Network Isolation, Socket Proxy, Gateway Actuator Isolation, Prod TLS Overlay — **COMPLETE (CORE LIVE VERIFIED)**
- **M9 / M9.1**: `k6` Framework, Multi-Network Eureka DNS Fix, SQL/JPQL Analytics Refactor, Before/After Benchmarks — **COMPLETE (CORE LIVE VERIFIED)**
- **M9.2**: Distributed Systems Scalability, Resilience & Capacity Validation — **PLANNING COMPLETE** (awaiting review/authorization)

---

## 14. Known Limitations & Future Roadmap

- Local Kafka currently runs as a single-node KRaft broker without pre-provisioned multi-partition topics.
- Benchmarks cover 15-second load tiers; a 30-minute sustained soak test is planned under M9.2.
- `HS256` compatibility fallback remains enabled pending full `RS256`/JWKS cutover across all 8 verifiers.
- Production CA-signed MySQL TLS and Kafka `SASL_SSL` certificates are isolated in `docker-compose.prod-tls.yml` and require real PKI provisioning before any production deployment.
- Analytics covering indexes (`Flyway V2`) are deferred pending execution-plan validation at larger dataset sizes.
