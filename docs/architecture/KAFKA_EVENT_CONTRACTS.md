# Kafka Event Contracts (M5)

## Envelope Format
All events published by `purchase-order-service` to `stockflow.procurement.events.v1` use `ProcurementEventEnvelope`:
```json
{
  "eventId": "uuid",
  "eventType": "PurchaseOrderApproved",
  "eventVersion": 1,
  "aggregateId": "po-id",
  "aggregateVersion": 2,
  "occurredAt": "2026-12-28T18:00:00Z",
  "correlationId": "corr-id",
  "actorId": "user-id",
  "source": "purchase-order-service",
  "payload": {}
}
```

## Published Topics & Events
| Topic | Producer | Event Types |
|---|---|---|
| `stockflow.procurement.events.v1` | `purchase-order-service` | `PurchaseRequisitionCreated`, `PurchaseRequisitionSubmitted`, `PurchaseOrderCreated`, `PurchaseOrderSubmitted`, `PurchaseOrderApproved`, `PurchaseOrderRejected`, `PurchaseOrderCancelled`, `PurchaseOrderPartiallyReceived`, `PurchaseOrderFullyReceived`, `GoodsReceivingNoteCreated`, `GoodsReceivingNoteAccepted`, `GoodsReceivingNoteRejected` |

## Consumed Topics (`notification-service`)
- Consumer group: `stockflow-notification-service` (`auto-offset-reset=earliest`)
- Subscribes to:
  - `stockflow.procurement.events.v1`
  - `stockflow.inventory.events.v1`
- Idempotency: Persists `event_id` as primary key in `notification_consumer_inbox`; duplicates are skipped before creating notifications.
- Failed messages throw `IllegalStateException` and are **not** marked processed.
