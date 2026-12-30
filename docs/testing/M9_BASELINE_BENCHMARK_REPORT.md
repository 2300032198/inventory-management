# StockFlow M9.1 — Baseline Benchmark Report

**Date:** 2026-12-29  
**Environment:** Apple Silicon (macOS), Docker Desktop `28.3.2` (`aarch64`, 10 CPUs, `7.654 GiB` RAM), 19 StockFlow containers running  
**Tool:** `grafana/k6:0.54.0` executed against `http://host.docker.internal:18080` (full API Gateway + JWT auth + segmented Docker networks)

## Scope

Baseline measurements captured **before** refactoring `ProcurementAnalyticsService.compute()` from in-memory `findAll()` + N+1 lazy loading to JPQL aggregate queries.

All traffic traversed:
- `k6` → `stockflow-gateway` (`18080`) → JWT verification → Eureka DNS discovery → domain microservices → MySQL `8.4.13`.
- No authentication, authorization, or security controls were bypassed or weakened.

## Prerequisite Infrastructure Fix

During initial smoke testing across the M8.1 segmented Docker networks, `api-gateway` returned `HTTP 502` after `5.02s` because domain services attached to multiple Docker networks (`app`, `data`) registered their unreachable `stockflow_data` IP addresses in Eureka.

- **Fix applied:** Set `EUREKA_PREFER_IP: "false"`, `EUREKA_INSTANCE_PREFER_IP_ADDRESS: "false"`, and `EUREKA_INSTANCE_HOSTNAME: <service>` across all 7 domain services in `docker-compose.yml`.
- **Verification:** All 8 Eureka client applications registered `UP` using Docker DNS hostnames (`purchase-order-service`, `auth-service`, `inventory-service`, etc.).

## Baseline Measurements (Pre-Optimization)

| Scenario | Script | VUs | Duration | Checks | Failed | RPS | Avg | Median | P90 | P95 | Max |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Smoke | `performance/scenarios/smoke.js` | 1 | 15s | 97/97 (100%) | 0.00% | 6.16 | 37.93ms | 17.35ms | 34.10ms | 82.69ms | 673.82ms |
| Baseline Load | `performance/scenarios/load.js` | 10 | 15s | 695/695 (100%) | 0.00% | 44.87 | 16.81ms | 12.49ms | 20.70ms | 25.49ms | 486.23ms |
| Normal Load | `performance/scenarios/load.js` | 25 | 15s | 1774/1774 (100%) | 0.00% | 114.08 | 12.29ms | 9.37ms | 19.86ms | 26.85ms | 347.86ms |

`load.js` randomly distributes requests across 7 authenticated read endpoints:
- `GET /api/v1/products`
- `GET /api/v1/suppliers`
- `GET /api/v1/warehouses`
- `GET /api/v1/inventory/balances`
- `GET /api/v1/procurement/summary`
- `GET /api/v1/procurement/analytics`
- `GET /api/v1/notifications/unread-count`

## Notes
- Cold-start max latency (`347ms`–`673ms`) reflects initial connection pool / JVM JIT warmup.
- No fabricated metrics; all figures are taken directly from `k6` stdout summaries.
