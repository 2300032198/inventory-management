# GRN → InventoryService Integration (M5)

## Actual InventoryService Contract (M4)
- Endpoint: `POST /api/v1/inventory/receipts`
- Header: `Idempotency-Key: GRN-<grnId>-<grnItemId>`
- Correlation header: `X-Correlation-Id`
- Payload:
  ```json
  {
    "productId": "...",
    "warehouseId": "...",
    "binId": "...",
    "quantity": 4.0000,
    "unitOfMeasure": "EACH",
    "referenceType": "GRN",
    "referenceId": "<grnId>",
    "reasonCode": "PURCHASE_RECEIPT",
    "notes": "GRN acceptance receipt",
    "openingBalance": false
  }
  ```

## Transaction & Retry Design
1. `GrnService.accept(...)` runs inside a single `stockflow_po` DB transaction:
   - Updates `purchase_order_items.received_quantity`
   - Transitions PO status to `PARTIALLY_RECEIVED` or `FULLY_RECEIVED`
   - Inserts `purchase_order_receipts` (`integration_status = PENDING`) with deterministic `idempotency_key`
   - Enqueues `GoodsReceivingNoteAccepted` and PO receipt outbox events
2. After commit, `ProcurementController.acceptGrn(...)` triggers `GrnService.dispatchSingleReceipt(...)` (when `stockflow.procurement.external.inventory-dispatch-enabled=true`).
3. On transient failure, the receipt moves to `RETRY_PENDING` with bounded exponential backoff (`min(300s, 5s * 2^attempt)`) and is retried by `InventoryReceiptRetryScheduler` using the **exact same `Idempotency-Key`**, guaranteeing zero duplicate inventory.
4. After `max-retries` failures, the receipt moves to `FAILED` for operator visibility in the Procurement Dashboard and GRNs page.
