# Kafka KRaft Topic Manifest (Reserved for M2+)

Auto-topic creation is intentionally disabled (`KAFKA_AUTO_CREATE_TOPICS_ENABLE=false`).
Topics will be provisioned explicitly via init scripts as each milestone introduces producers/consumers:

| Topic | Partitions | Key | Milestone |
|---|---|---|---|
| `stockflow.auth.events.v1` | 3 | `userId` | M2+ |
| `stockflow.product.events.v1` | 3 | `productId` | M2 |
| `stockflow.inventory.events.v1` | 6 | `skuId` | Future |
| `stockflow.po.events.v1` | 3 | `poId` | Future |
| `stockflow.notifications.dlq` | 3 | `eventId` | Future |
