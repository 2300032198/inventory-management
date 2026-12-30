# StockFlow M7 Acceptance Criteria & Definition of Done

## Mandatory Acceptance Criteria
1. **Structured Logging:** All 9 services emit valid JSON logs containing `timestamp`, `level`, `service`, `correlationId`, `traceId`, `spanId`, and `message`.
2. **Trace Propagation:** A single request through `api-gateway` → `purchase-order-service` → `product/supplier/warehouse/inventory` → Kafka → `notification-service` produces a connected multi-span trace in Tempo.
3. **Log Aggregation:** Logs from all 9 backend services are searchable in Loki via Grafana Explore with `service` and `traceId` filtering.
4. **Cross-Signal Correlation:** Clicking a `traceId` in Loki opens the trace in Tempo; clicking a trace span jumps to matching logs in Loki.
5. **Alerting:** All 7 alert categories evaluate in Prometheus without syntax errors, and Alertmanager receives a controlled synthetic alert (e.g., stopped test target) and resolves it upon recovery.
6. **Health & Readiness:** All 9 services expose consistent `/actuator/health/liveness` and `/actuator/health/readiness` probes.
7. **Failure Recovery:** Independent restarts of Tempo, Loki, Alertmanager, Prometheus, and Grafana do not crash any business microservice; Kafka/consumer restart recovers with zero lost or duplicated notifications.
8. **Security:** No passwords, JWTs, refresh tokens, or `Authorization` headers appear in Loki or Tempo; monitoring ports remain bound to `127.0.0.1`.
9. **Regression:** Full 9-module Maven reactor (including MySQL 8.4 Testcontainers) and frontend `typecheck`/`lint`/`test`/`build` pass with zero weakened tests.

## Key Risks
- **RAM pressure** on 7.65 GiB Docker Desktop VM (mitigated in `M7_RESOURCE_ESTIMATE.md` via single-binary local modes and retention caps).
- **Kafka header tracing mismatch** if Spring Kafka observation is not explicitly enabled on both `KafkaTemplate` and `@KafkaListener` container factory.
- **High-cardinality labels** in Prometheus/Loki (never put `userId`, `eventId`, or `poNumber` in metric labels).
