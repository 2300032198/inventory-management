# StockFlow M9.2 — Transactional Outbox Reliability Plan

## Current State
Outbox tables exist independently per owning service (`product`, `supplier`, `warehouse`, `inventory`, `purchase-order`) with ~5-second fixed-delay polling publishers.

## Hardening & Scalability Tasks
1. **Multi-replica safety**: Query pending rows with `ORDER BY created_at ASC LIMIT :batchSize FOR UPDATE SKIP LOCKED` (MySQL `8.4` supported) so multiple replicas never double-claim the same batch.
2. **Adaptive polling & batch sizing**: Parameterize `batch-size` (default `50`) and `poll-interval-ms` (default `1000` ms under backlog, backing off up to `5000` ms when idle).
3. **Retry & dead-letter transition**: Exponential backoff (`attempts`, `next_attempt_at`), max-attempts cap transitioning poisoned outbox rows to `FAILED` with operator visibility (never silently dropped).
4. **Observability**: Expose Micrometer gauges per service:
   - `stockflow_outbox_pending_count`
   - `stockflow_outbox_oldest_pending_age_seconds`
   - `stockflow_outbox_publish_latency_seconds`
5. **Alerting**: Prometheus alert when `stockflow_outbox_oldest_pending_age_seconds > 60` for `2m` or `stockflow_outbox_failed_count > 0`.
6. **Tests**: Concurrent dual-publisher Testcontainers test verifying zero lost rows and clean duplicate-safe delivery to Kafka + consumer inbox.
