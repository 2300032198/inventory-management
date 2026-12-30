# M6 Integration Test Report (Live Apple Silicon + Docker Desktop)

## Environment
- Host: macOS `15.4.1`, Apple Silicon `arm64`
- Docker Desktop: `ServerVersion=28.3.2`, `Arch=aarch64`, `10 CPUs`, `~7.65 GiB RAM`
- Docker Compose: `v2.39.1-desktop.1`
- Java: OpenJDK `21.0.9`, Maven `3.9.11`
- MySQL: `8.4.13` (all 7 logical databases provisioned)
- Kafka: `apache/kafka:3.9.0` (KRaft mode, 5 topics created)

## Live Verification Summary
| Check | Status | Evidence |
|---|---|---|
| `docker compose config --quiet` | **PASS** | `DOCKER_COMPOSE_V2_VALID` |
| All 9 backend Docker images built (ARM64) | **PASS** | 9/9 images built (`1m29s`) |
| All 12 containers healthy | **PASS** | `mysql`, `redis`, `kafka`, `discovery`, `auth`, `product`, `supplier`, `warehouse`, `inventory`, `po`, `notification`, `gateway` |
| All 8 Eureka client apps `UP` | **PASS** | All 8 services registered `1 UP` |
| `PurchaseOrderMySql84IntegrationTest` | **PASS** | `1/1` passed on real MySQL `8.4.13` |
| `NotificationMySql84IntegrationTest` | **PASS** | `1/1` passed on real MySQL `8.4.13` (Flyway V1+V2 applied) |
| Gateway routing & auth (`401` unauth, `200` auth) | **PASS** | All 12 GET endpoints verified |
| Live cross-service PO + idempotency + self-approval `403` | **PASS** | `PO-2026-000001` created, replayed, submitted, self-approval blocked |
| Live Outbox → Kafka KRaft → NotificationService | **PASS** | `PurchaseOrderCreated` & `PurchaseOrderSubmitted` persisted |
| Live poison message → Kafka KRaft → DLQ | **PASS** | `DEAD_LETTERED` record persisted for `{invalid-poison-json` |
| Prometheus & Grafana live scraping (M6.1) | **PASS** | `9/9` targets `up`, Grafana datasource & 6-panel dashboard provisioned, traffic delta `+22`, restart persistence verified |
| Frontend `typecheck`, `lint`, `vitest`, `build` | **PASS** | `11/11` files (`16/16` tests), Vite build `1.79s` |

## Defects Caught & Fixed Live
1. `auth-service` (`AdminBootstrapRunner` / `AuthAuditService`): `REQUIRES_NEW` audit insert caused MySQL `8.4` FK violation (`fk_auth_audit_user`) before initial admin committed. Fixed by adding `recordInCurrentTx(...)` and flushing admin row first.
2. `docker-compose.yml` (`purchase-order-service`): mismatched env vars (`EUREKA_SERVER_URL` → `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`, `PO_SERVICE_PORT` → `SERVER_PORT`, `PO_KAFKA_*`, `*_SERVICE_BASE_URL`).
3. `notification-service` (`JwtAuthenticationFilter`): double-prefixed `"ROLE_ROLE_ADMIN"` causing `403` on DLQ endpoints for real `ROLE_ADMIN` tokens. Fixed to avoid duplicating `ROLE_`.
