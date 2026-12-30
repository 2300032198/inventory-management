# StockFlow M9.2 — Inventory Consistency Plan

> **Core Invariant:** Inventory correctness always takes priority over raw throughput.

## Concurrent Workflows to Validate Live

1. **Concurrent stock issue / adjustment**: Multiple VUs attempt to deduct from the same SKU/bin simultaneously; total issued must never exceed starting `on_hand` (zero negative stock).
2. **Concurrent reservation contention**: Multiple VUs race to reserve overlapping quantities; `reserved <= on_hand` and `available = on_hand - reserved >= 0` must hold after every commit.
3. **Concurrent GRN receipt submission**: Duplicate submits with identical `Idempotency-Key` must create exactly one ledger entry and one balance increment.
4. **Partial & full receiving updates**: Concurrent GRNs against the same PO must never exceed `ordered_quantity` (`OVER_RECEIPT_NOT_ALLOWED`).
5. **Transaction isolation & locking verification**: Verify `PESSIMISTIC_WRITE` row locks on `inventory_balances`, `purchase_orders`, and `procurement_sequences` prevent lost updates under MySQL `8.4` InnoDB `REPEATABLE READ`.
6. **Event ordering & reconciliation**: After concurrent bursts, run ledger-vs-balance SQL reconciliation and assert:
   - `SUM(stock_ledger.signed_quantity) == inventory_balances.on_hand` for every `(product_id, bin_id)`.
   - Zero duplicate `event_id` entries in `notification-service` inbox.
   - Zero orphaned `purchase_order_receipts` stuck in `PENDING` after scheduler recovery.
