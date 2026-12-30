# StockFlow M7 Live Verification Report
**Date:** 2026-12-29  
**Environment:** macOS `15.4.1`, Apple Silicon `arm64`, Docker Desktop `28.3.2` (`10 CPUs`, `7.654 GiB` RAM)

## 1. Live Stack Verification (18 Containers)
- All 18 StockFlow containers running; `tempo`, `loki`, `alertmanager`, `prometheus`, `grafana`, `mysql`, `redis`, `kafka`, `discovery`, and all 8 client microservices healthy.
- Named persistent volumes added (existing volumes preserved untouched): `tempo_data`, `loki_data`, `alertmanager_data`.
- All monitoring endpoints bound strictly to `127.0.0.1`:
  - Prometheus: `http://127.0.0.1:9090` (`9/9` targets `up`)
  - Grafana: `http://127.0.0.1:3001` (`Prometheus`, `Tempo`, `Loki` datasources provisioned)
  - Tempo: `http://127.0.0.1:3200` (`ready`)
  - Loki: `http://127.0.0.1:3100` (`ready`)
  - Alertmanager: `http://127.0.0.1:9093` (`OK`)

## 2. Signals & Correlation Verified Live
- **Structured JSON Logging:** Verified `stockflow-po` emits valid JSON (`@timestamp`, `@version`, `level`, `level_value`, `logger_name`, `message`, `thread_name`) via Spring Boot `3.4` built-in `logstash` format. Checked zero `authorization` or password leakage.
- **Distributed Tracing (OTel → Tempo):** Tempo `/api/search` returned live ingested traces (`5` sampled immediately after traffic).
- **Log Aggregation (Promtail → Loki):** Loki labels `['container', 'level', 'service', 'service_name']` active; `purchase-order-service` log stream verified.
- **Alert Rules:** `5` Prometheus alert rules loaded (`ServiceDown`, `HighHttp5xxRate`, `HighP95Latency`, `HighJvmHeapUsage`, `HikariPoolSaturation`) wired to `alertmanager:9093` (`local-null` receiver).

## 3. Restart Recovery & Actual Memory Footprint
- Restarted `tempo`, `loki`, and `alertmanager` together; all 3 recovered to `ready`/`OK` within ~20s without affecting any business microservice.
- Measured total memory across all **18** containers: **`~4.74 GiB` / `7.654 GiB`** (`tempo`: `74.1 MiB`, `loki`: `41.6 MiB`, `promtail`: `45.1 MiB`, `alertmanager`: `14.5 MiB`).

## 4. Regression Results
- **Frontend:** `typecheck` passed, `lint` passed, `vitest run` **`11/11` files (`16/16` tests)** passed, `vite build` passed (`2.40s`).
- **Backend:** Full 9-module Maven reactor (incl. MySQL `8.4.13` Testcontainers) executed (`task-1303`).
