# Procurement Lifecycle (M5)

## Purchase Requisition (`PR-YYYY-NNNNNN`)
`DRAFT` → `SUBMITTED` → `CONVERTED_TO_PO` (or `CANCELLED` from non-terminal states).

## Purchase Order (`PO-YYYY-NNNNNN`)
Enforced in `PurchaseOrderStatus`:
- `DRAFT` → `PENDING_APPROVAL` | `CANCELLED`
- `PENDING_APPROVAL` → `APPROVED` | `REJECTED` | `CHANGES_REQUESTED` | `CANCELLED`
- `CHANGES_REQUESTED` → `PENDING_APPROVAL` | `CANCELLED`
- `APPROVED` → `PARTIALLY_RECEIVED` | `FULLY_RECEIVED` | `CANCELLED`
- `PARTIALLY_RECEIVED` → `PARTIALLY_RECEIVED` | `FULLY_RECEIVED`
- `FULLY_RECEIVED` → `CLOSED`
- Terminal states: `REJECTED`, `CLOSED`, `CANCELLED`

### Concurrency & Controls
- **Self-approval guard**: When `stockflow.procurement.approval.prevent-self-approval=true`, a creator (`createdBy`) cannot approve their own PO (`403 SELF_APPROVAL_FORBIDDEN`).
- **Optimistic + pessimistic locking**: Transactions lock the PO row (`PESSIMISTIC_WRITE`) and optionally verify `expectedVersion` (`409 VERSION_CONFLICT`).
- **Server-authoritative totals**: Computed strictly with `BigDecimal` scaled to 4 decimal places (`RoundingMode.HALF_UP`).

## Goods Receiving Note (`GRN-YYYY-NNNNNN`)
- Allowed only for POs in `APPROVED` or `PARTIALLY_RECEIVED`.
- Enforces invariant: `accepted + rejected + damaged = received`.
- Rejects over-receipt (`accepted > outstanding`) unless `stockflow.procurement.approval.allow-over-receipt=true`.
- Acceptance atomically updates `purchase_order_items.received_quantity`, transitions PO status (`PARTIALLY_RECEIVED` or `FULLY_RECEIVED`), creates `purchase_order_receipts` records, and enqueues outbox events.
