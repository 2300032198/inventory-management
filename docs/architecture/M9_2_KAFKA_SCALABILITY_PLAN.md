# StockFlow M9.2 — Kafka Scalability Plan

> **Note:** Local Kafka currently lists only `__consumer_offsets` until events are published. Do **not** claim multi-partition operation until implemented and verified live.

## Target Topic Architecture

| Topic | Partitions (Local / Prod) | Partition Key | Ordering Guarantee |
|---|---:|---|---|
| `stockflow.product.events.v1` | `3` / `6+` | `productId` | Per-product lifecycle ordering |
| `stockflow.supplier.events.v1` | `3` / `6+` | `supplierId` | Per-supplier ordering |
| `stockflow.warehouse.events.v1` | `3` / `6+` | `warehouseId` | Per-warehouse ordering |
| `stockflow.inventory.events.v1` | `6` / `12+` | `productId:warehouseId` | Per-SKU/warehouse movement ordering |
| `stockflow.procurement.events.v1` | `3` / `6+` | `purchaseOrderId` | Per-PO lifecycle ordering |

## Engineering Tasks
1. Add idempotent Kafka topic-provisioning init job (`kafka-topics.sh --create --if-not-exists`) with explicit partition counts and retention policies.
2. Enable producer idempotence (`enable.idempotence=true`, `acks=all`, bounded retries, `max.in.flight.requests.per.connection=5`).
3. Configure Spring Kafka listener container concurrency matching partition counts (`concurrency=3` for `notification-service`).
4. Measure consumer lag via Micrometer/Kafka consumer metrics in Prometheus and add a Grafana lag panel + alert rule.
5. Verify duplicate delivery handling (idempotent consumer inbox), poison-message DLQ routing, and bounded ADMIN replay under load.
