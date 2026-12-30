# StockFlow M9.2 — Database Capacity Plan

## Objective
Evaluate query plans, index selectivity, lock contention, and connection-pool sizing on realistic data volumes before committing schema changes (`Flyway V2`).

## Target Queries for `EXPLAIN ANALYZE` (MySQL 8.4)
1. `PurchaseOrderRepository.getOrderSummary(...)` — status filter + `SUM(total_amount)` conditional aggregation.
2. `PurchaseOrderRepository.findTopSuppliers(...)` — `WHERE status NOT IN (...) GROUP BY supplier_id ORDER BY SUM(total_amount) DESC LIMIT 5`.
3. `PurchaseOrderItemRepository.sumOutstandingReceivableQuantity(...)` — join `purchase_order_items` ↔ `purchase_orders` filtered on `status IN ('APPROVED','PARTIALLY_RECEIVED')`.
4. `GoodsReceivingNoteRepository.findAcceptedProcessingTimestamps(...)` — filtered on `status = 'ACCEPTED'` with non-null timestamps.

## Candidate Covering Indexes (Evaluate Before Implementing)
- `purchase_orders(status, supplier_id, total_amount, supplier_name_snapshot)`
- `purchase_order_items(purchase_order_id, ordered_quantity, received_quantity)`
- `goods_receiving_notes(status, received_at, inspected_at)`

> **Rule:** Never edit `V1__init_po_schema.sql`. Add a new `V2__add_analytics_indexes.sql` **only** after synthetic seed tests (10k–100k POs) prove measurable scan/latency improvement that justifies write-amplification overhead.

## Additional Capacity Checks
- HikariCP pool sizing (`maximum-pool-size`, `connection-timeout`, `leak-detection-threshold`).
- Slow-query log capture (`long_query_time = 0.2s` during benchmark runs).
- InnoDB lock-wait & deadlock inspection (`SHOW ENGINE INNODB STATUS`).
