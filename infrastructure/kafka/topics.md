# Kafka KRaft Topic Manifest (M9.2.1)

Auto-topic creation is intentionally disabled (`KAFKA_AUTO_CREATE_TOPICS_ENABLE=false`).
All topics are provisioned idempotently via `infrastructure/kafka/init-topics.sh` (wired as the `kafka-init` one-shot service in `docker-compose.yml`).

| Topic | Partitions (Local) | Replication (Local) | Partition Key | Ordering Guarantee | Retention | Producer | Consumer |
|---|---:|---:|---|---|---|---|---|
| `stockflow.product.events.v1` | `3` | `1` | `productId` | Per-product lifecycle | `7d` | `product-service` | Future consumers |
| `stockflow.supplier.events.v1` | `3` | `1` | `supplierId` | Per-supplier lifecycle | `7d` | `supplier-service` | Future consumers |
| `stockflow.warehouse.events.v1` | `3` | `1` | `warehouseId` | Per-warehouse lifecycle | `7d` | `warehouse-service` | Future consumers |
| `stockflow.inventory.events.v1` | `6` | `1` | `productId:warehouseId` (or `aggregateId`) | Per-SKU / aggregate movement | `7d` | `inventory-service` | `notification-service` (`concurrency=6`) |
| `stockflow.procurement.events.v1` | `3` | `1` | `purchaseOrderId` (or `aggregateId`) | Per-PO lifecycle | `7d` | `purchase-order-service` | `notification-service` (`concurrency=3`) |
| `stockflow.notifications.dlq` | `3` | `1` | `eventId` | Per-event DLQ audit | `30d` | Future broker DLQ bridge | Operators / ADMIN replay |

> **Production note:** Override `KAFKA_REPLICATION_FACTOR=3` (with `min.insync.replicas=2`) and scale partition counts via environment variables on multi-broker clusters.
> Local `notification-service` DLQ persistence uses the dedicated MySQL tables `notification_dlq_events` + `notification_dlq_replay_history` (`Flyway V2`) with ADMIN-gated replay (`DlqController`).
