# StockFlow M9.1 — Live Verification Report

**Date:** 2026-12-29  
**Environment:** Apple Silicon macOS, Docker Desktop `28.3.2` (`aarch64`), OpenJDK `21.0.9`

## 1. Runtime Health & Service Discovery

| Check | Result | Evidence |
|---|---|---|
| StockFlow containers | **PASS** | `19/19` running (`17/17` healthcheck-enabled containers `healthy`; `stockflow-promtail` and `stockflow-socket-proxy` `Up`) |
| Eureka client apps | **PASS** | `8/8` registered `UP` (`API-GATEWAY`, `AUTH-SERVICE`, `INVENTORY-SERVICE`, `NOTIFICATION-SERVICE`, `PRODUCT-SERVICE`, `PURCHASE-ORDER-SERVICE`, `SUPPLIER-SERVICE`, `WAREHOUSE-SERVICE`) using Docker DNS hostnames |
| Prometheus targets | **PASS** | `9/9` targets `UP` |
| Rebuilt `stockflow-po` | **PASS** | Rebuilt via `Dockerfile.backend`, restarted, Eureka `UP`, Prometheus `9/9 UP` |

## 2. Security Regression (M8.1 Preserved)

| Control | Result | Evidence |
|---|---|---|
| Persistent RSA-2048 JWKS `kid` | **PASS** | `auth-service` serves `alg: RS256`, `kid: sf-rsa-97a387919bb3` |
| Gateway public actuator blocked | **PASS** | `GET http://127.0.0.1:18080/actuator/prometheus` → `HTTP 404` (internal port `9081` only) |
| Promtail Docker socket removed | **PASS** | `docker inspect stockflow-promtail --format '{{json .Mounts}}'` contains no `docker.sock` mount |
| Network isolation (`gateway → mysql`) | **PASS** | `nc -z -w 2 mysql 3306` from `stockflow-gateway` → `GW_MYSQL_BLOCKED` |

## 3. Automated Regression Suites

| Suite | Result | Details |
|---|---|---|
| Backend Maven reactor (9 modules) | **PASS** | `mvn -B test` with OpenJDK 21: **47/47 tests passed**, `0` failures, `0` errors, `0` skipped (`01:03 min`), incl. `PurchaseOrderMySql84IntegrationTest` & `NotificationMySql84IntegrationTest` |
| Frontend `typecheck` (`tsc --noEmit`) | **PASS** | Exit 0 |
| Frontend `lint` (`eslint src`) | **PASS** | Exit 0 |
| Frontend `test` (`vitest run --run`) | **PASS** | `11/11` files, **16/16 tests passed** (`3.26s`) |
| Frontend `build` (`tsc -b && vite build`) | **PASS** | Built cleanly (`1.98s`) |

## 4. Infrastructure & Kafka Observations

- `stockflow-kafka` (`3.9.0` KRaft) currently lists only `__consumer_offsets` (application topics are created on first event publish; no destructive broker reset or volume change performed).
- All existing persistent volumes (MySQL, Kafka, Prometheus, Grafana, Tempo, Loki, Alertmanager) were preserved intact.
- No unrelated host containers were modified.
