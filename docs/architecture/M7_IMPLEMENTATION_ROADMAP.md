# StockFlow M7 Implementation Roadmap

## Dependency Graph
```mermaid
flowchart LR
  P1["Phase 1: Structured JSON Logging + MDC"] --> P2["Phase 2: OTel Tracing + Tempo"]
  P1 --> P3["Phase 3: Loki + Log Shipper"]
  P2 --> P4["Phase 4: Grafana Correlations (Trace↔Log↔Metric)"]
  P3 --> P4
  P5["Phase 5: Prometheus Rules + Alertmanager"] --> P6["Phase 6: Failure Injection & Tests"]
  P4 --> P6
```

## Implementation Phases
1. **Phase 1 — Structured JSON Logging (0.5 day):**
   - Enable Spring Boot `3.4` built-in structured console logging (`logstash` JSON) across all 9 services.
   - Add `logging:` config to `notification-service` and standardize `service`, `correlationId`, `traceId`, `spanId` fields.
   - Verify no passwords, JWTs, or `Authorization` headers are logged.
2. **Phase 2 — OpenTelemetry Tracing & Tempo (1 day):**
   - Add `micrometer-tracing-bridge-otel` and `opentelemetry-exporter-otlp` to `backend/pom.xml`.
   - Propagate W3C `traceparent` across `api-gateway`, `RestClient`, and Kafka producer/consumer headers.
   - Add `tempo` container (`127.0.0.1:3200` internal/local, OTLP `4317`/`4318`) with named volume `tempo_data`.
3. **Phase 3 — Loki Log Aggregation (0.5–1 day):**
   - Add `loki` (`127.0.0.1:3100`) + lightweight shipper (Promtail/Alloy) collecting `stockflow-*` container logs.
   - Configure named volume `loki_data` and 7-day local retention.
4. **Phase 4 — Unified Grafana Observability (0.5 day):**
   - Provision `Tempo` and `Loki` datasources alongside `Prometheus`.
   - Configure `derivedFields` (`traceId` → Tempo) and `tracesToLogsV2` (Tempo → Loki).
5. **Phase 5 — Alerting Rules & Alertmanager (0.5–1 day):**
   - Add `prom/alertmanager:v0.27.0` (`127.0.0.1:9093`) and Prometheus `rule_files` covering:
     - `ServiceDown` (`up == 0` for `1m`)
     - `HighHttp5xxRate` (`5xx / total > 5%` for `2m`)
     - `HighP95Latency` (`P95 > 1.0s` for `5m`)
     - `HighJvmHeapUsage` (`heap used / max > 85%` for `5m`)
     - `HikariPoolSaturation` (`active / max > 80%` for `2m`)
     - `KafkaConsumerLagHigh` (when lag metric exposed)
     - `NotificationDlqBacklog` (via custom Micrometer gauge)
6. **Phase 6 — Automated Tests & Controlled Failure Injection (1 day):**
   - Unit/integration tests for `traceparent` propagation (HTTP + Kafka) and JSON log redaction.
   - Controlled restarts: Kafka broker restart, `notification-service` restart, `prometheus`/`tempo`/`loki` restart without data loss.

## Estimated Total Effort
- **~4–5 engineering days** (phased incrementally without rewriting business logic).

## Rollback Strategy
- All M7 additions are additive (observability sidecars + config). Roll back by disabling OTLP export (`management.tracing.enabled=false`), restoring plain-text logging profile, and stopping only new observability containers (`tempo`, `loki`, `promtail`, `alertmanager`). Never touch existing DB/Kafka volumes.
