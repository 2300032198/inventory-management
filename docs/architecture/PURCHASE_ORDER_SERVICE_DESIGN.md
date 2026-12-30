# PurchaseOrderService Design (M5)

- **Port:** `8086`
- **Database:** `stockflow_po` (MySQL 8.4, Flyway `V1__init_po_schema.sql`)
- **API Prefix:** `/api/v1/procurement/**`
- **Kafka Topic:** `stockflow.procurement.events.v1`

## Domain Tables
1. `procurement_sequences` (row-locked `PR`, `PO`, `GRN` numbering)
2. `purchase_requisitions` & `purchase_requisition_items`
3. `purchase_orders` & `purchase_order_items` (`BigDecimal`, server-authoritative totals)
4. `purchase_order_approvals` & `purchase_order_status_history`
5. `goods_receiving_notes` & `goods_receiving_note_items`
6. `purchase_order_receipts` (InventoryService sync ledger & retry state)
7. `purchase_order_idempotency` (SHA-256 request-hash replay guard)
8. `purchase_order_outbox_events` (transactional outbox)

## Concurrency & Integration Safety
- `PESSIMISTIC_WRITE` locks on sequences, requisitions, purchase orders, and GRNs inside transactions.
- `@Version` optimistic locking with explicit `expectedVersion` check on approvals/rejections.
- External REST validations (`ProductService`, `SupplierService`, `WarehouseService`) execute in `ProcurementController` **before** entering locked DB transactions.
- GRN acceptance records `purchase_order_receipts` with stable idempotency keys (`GRN-<grnId>-<grnItemId>`) transactionally, then dispatches to `POST /api/v1/inventory/receipts` with bounded exponential backoff retries via `InventoryReceiptRetryScheduler`.
