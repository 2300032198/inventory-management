# StockFlow M9 Resource Baseline & Acceptance Criteria

## Measured M8.1 Stack Baseline (Docker Desktop `7.654 GiB` RAM)
- 19 containers running (all 9 microservices + `mysql`, `redis`, `kafka`, `prometheus`, `grafana`, `tempo`, `loki`, `promtail`, `alertmanager`, `docker-socket-proxy`).
- M7 18-container baseline measured at **`~4.74 GiB` / `7.654 GiB`**; `docker-socket-proxy` adds `~10–20 MiB`.
- Measured Gateway analytics latency (`n=30`, `errors=0`): **P50 `10.6 ms`**, **P95 `16.2 ms`**, **P99 `30.0 ms`**.

## M9 Measurable Targets (Baseline Load Test: 25 VUs, 5m)
- Read endpoints (`GET /api/v1/products`, `/inventory/balances`, `/procurement/analytics`): **P95 < 150 ms**, error rate **< 0.5%**.
- Write endpoints (`POST /api/v1/procurement/purchase-orders`, `/inventory/receipts`): **P95 < 300 ms**, error rate **< 0.5%**.
- Inventory invariants under concurrency: **100%** (zero negative stock, zero duplicate ledger entries).
- No unbounded heap growth during 30m soak test.
