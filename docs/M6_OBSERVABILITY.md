# M6 Observability Guide (Live Verified — M6.1)

## Live Monitoring Stack (`docker-compose.yml`)
- **Prometheus** (`prom/prometheus:v2.54.1`): `http://127.0.0.1:9090` (named volume `prometheus_data`, read-only config mount, 15d retention, `/-/healthy` healthcheck)
- **Grafana** (`grafana/grafana:11.2.2`): `http://127.0.0.1:3001` (named volume `grafana_data`, read-only provisioning & dashboard mounts, admin password via `GRAFANA_ADMIN_PASSWORD` in `.env`, anonymous & sign-up disabled)
- Port `3001` is the default host port for Grafana to avoid colliding with local port `3000`.

## Scrape Exposure & Network Boundary
- Added `io.micrometer:micrometer-registry-prometheus` to `backend/pom.xml` (managed by Spring Boot `3.4.12`).
- All 9 services expose `health,info,prometheus` with `http.server.requests` percentiles histograms enabled.
- All 7 servlet `SecurityConfig` classes permit `/actuator/prometheus` strictly on the internal `stockflow-network` Docker DNS; the API Gateway does **not** route `/actuator/**` publicly.

## Live Verified Metrics (2026-12-29)
- **Scrape Targets**: **9/9 UP** (`stockflow-auth`, `stockflow-discovery`, `stockflow-gateway`, `stockflow-inventory`, `stockflow-notification`, `stockflow-procurement`, `stockflow-product`, `stockflow-supplier`, `stockflow-warehouse`)
- **Grafana Provisioning**: Default datasource `Prometheus` (`http://prometheus:9090`), dashboard `StockFlow Platform Overview (M6)` (`uid=stockflow-m6-overview`, 6 panels)
- **Verified PromQL Families**:
  - `http_server_requests_seconds_count`: **9 series** (traffic delta verified: `stockflow-procurement` moved `5 → 27` after 20 calls, `29` retained after restart)
  - `http_server_requests_seconds_bucket` (P95 latency): **9 series**
  - `http_server_requests_seconds_count{status=~"5.."}`: `0 series` (zero 5xx errors emitted)
  - `jvm_memory_used_bytes{area="heap"}`: **9 series**
  - `hikaricp_connections_active`: **7 series** (all 7 DB-backed services)
  - `kafka_consumer_fetch_manager_records_consumed_total`: **1 series** (`stockflow-notification`)
