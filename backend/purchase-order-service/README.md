# PurchaseOrderService (M5)

Independent Spring Boot microservice owning the StockFlow procurement lifecycle (`stockflow_po`, port `8086`).

## Responsibilities
- Purchase requisitions (`PR-YYYY-NNNNNN`) with creation, submission, cancellation, and conversion.
- Purchase orders (`PO-YYYY-NNNNNN`) with `BigDecimal` server-authoritative totals, idempotency, draft editing, approval workflow, self-approval guard, optimistic/pessimistic locking, and immutable status history.
- Goods Receiving Notes (`GRN-YYYY-NNNNNN`) enforcing `accepted + rejected + damaged = received`, over-receipt policy, cumulative PO receipt tracking, and automatic `PARTIALLY_RECEIVED` / `FULLY_RECEIVED` transitions.
- Reliable InventoryService integration (`POST /api/v1/inventory/receipts`) using stable per-GRN-item idempotency keys (`GRN-<grnId>-<grnItemId>`), explicit integration states (`PENDING`, `PROCESSING`, `SUCCEEDED`, `RETRY_PENDING`, `FAILED`), and bounded exponential backoff retries.
- Transactional outbox publishing versioned procurement events to `stockflow.procurement.events.v1`.

## API Prefix
- `/api/v1/procurement/**` (routed through API Gateway on port `8080`)
