# StockFlow M7 Architecture Audit
**Status:** Read-Only Audit & Blueprint (no source, Compose, or container changes made)  
**Baseline:** M6 & M6.1 CLOSED / ACCEPTED (14/14 healthy containers, 8/8 Eureka apps UP, 9/9 Prometheus targets UP)

## 1. Current Architecture & Communication Paths
- **Edge & Discovery:** `api-gateway` (`8080`, host `18080`) → Eureka `discovery-server` (`8761`).
- **Domain Services (all Java 21, Spring Boot `3.4.12`, Spring Cloud `2024.0.3`):**
  - `auth-service` (`8081`, `stockflow_auth`)
  - `product-service` (`8082`, `stockflow_product`)
  - `supplier-service` (`8083`, `stockflow_supplier`)
  - `warehouse-service` (`8084`, `stockflow_warehouse`)
  - `inventory-service` (`8085`, `stockflow_inventory`)
  - `purchase-order-service` (`8086`, `stockflow_po`)
  - `notification-service` (`8087`, `stockflow_notification`)
- **Sync HTTP:** Gateway routes `/api/v1/**`; `purchase-order-service` calls `product-service`, `supplier-service`, `warehouse-service`, and `inventory-service` (`POST /api/v1/inventory/receipts`) via `RestClient`.
- **Async Messaging:** Apache Kafka `3.9.0` KRaft (`stockflow.{product,supplier,warehouse,inventory,procurement}.events.v1`). `notification-service` consumes `procurement` and `inventory` topics with inbox deduplication and DB-backed DLQ.
- **Current Observability (M6.1):** Prometheus `v2.54.1` scraping 9/9 `/actuator/prometheus` targets + Grafana `11.2.2` with 6-panel dashboard (`stockflow-m6-overview`).

## 2. Verified Findings
1. **Logging format:** 8/9 services configure plain-text console patterns under `logging:` in `application.yml`; `notification-service` has no `logging:` section and falls back to Spring Boot default. No `logback-spring.xml` or JSON encoder exists in any module.
2. **Correlation IDs:** `X-Correlation-Id` is propagated across `api-gateway` (`CorrelationIdGlobalFilter`) and servlet services (`CorrelationIdFilter` → `MDC["correlationId"]`), and forwarded by `ExternalProcurementClient`. Kafka events carry `correlationId` inside the JSON envelope payload (not Kafka record headers).
3. **Distributed tracing:** **Zero** tracing dependencies (`micrometer-tracing`, `opentelemetry`, `brave`, `otel`) exist across the repo.
4. **Log aggregation & Alerting:** **Zero** Loki, Promtail/Alloy, Tempo, or Alertmanager configs exist.
5. **Health & Readiness:** Actuator `health,info,prometheus` is exposed on all 9 services; `probes.enabled: true` is configured on most services, while `notification-service` uses default health settings without explicit liveness/readiness groups.

## 3. Identified Gaps for M7
| Area | Current State | Target M7 State |
|---|---|---|
| Tracing | None | Micrometer Tracing + OpenTelemetry OTLP exporter → Grafana Tempo |
| W3C Context | `X-Correlation-Id` only | `traceparent` + `X-Correlation-Id` across HTTP & Kafka headers |
| Logging | Plain text, inconsistent (`notification-service`) | Structured JSON (`logstash-logback-encoder` or Spring Boot 3.4 structured logging) with `traceId`, `spanId`, `correlationId`, `service` |
| Log Aggregation | `docker logs` only | Grafana Loki + Promtail/Alloy shipper with Grafana Tempo trace-to-logs links |
| Alerting | None | Prometheus alert rules + Alertmanager (service down, 5xx, P95 latency, JVM heap, HikariCP saturation, Kafka lag, DLQ count) |
| Resilience | Ad-hoc verification | Controlled failure-injection tests & recovery SLAs |

## 4. Recommended Technology Choices (Spring Boot 3.4.12 Native)
- **Structured Logging:** Spring Boot `3.4.x` built-in `logging.structured.format.console: logstash` (zero extra third-party encoder dependency!).
- **Distributed Tracing:** `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp` (BOM-managed by Spring Boot `3.4.12`).
- **Trace Backend:** `grafana/tempo:2.6.1` (monolithic single-binary mode, local filesystem storage).
- **Log Backend:** `grafana/loki:3.1.2` + `grafana/promtail:3.1.2` (or Grafana Alloy) reading Docker JSON logs.
- **Alerting:** `prom/alertmanager:v0.27.0` with Prometheus `rule_files` mounted read-only.
