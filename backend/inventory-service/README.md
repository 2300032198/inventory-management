# inventory-service — Inventory Engine (M4)

Spring Boot `3.4.12` microservice (Java `21`, port `8085`) owning the `stockflow_inventory` MySQL 8.4 database.

## Core Architecture
- **Authoritative immutable ledger (`stock_ledger`)**: Append-only movement history (`OPENING_BALANCE`, `RECEIPT`, `ISSUE`, `ADJUSTMENT_INCREASE`, `ADJUSTMENT_DECREASE`, `RESERVATION`, `RESERVATION_RELEASE`, `RESERVATION_CONSUMPTION`, `TRANSFER_OUT`, `TRANSFER_IN`, `REVERSAL`). Corrections use compensating entries; no setters/updates exist.
- **Balance projections (`inventory_balances`)**: `DECIMAL(19,4)` quantities with database `CHECK` invariants (`on_hand >= 0`, `reserved >= 0`, `reserved <= on_hand`) and unique `(product_id, bin_id)`. `available = on_hand - reserved`.
- **Concurrency & Idempotency**:
  - `PESSIMISTIC_WRITE` row locks (`findByProductIdAndBinIdForUpdate`, `findByIdForUpdate`) with deterministic `(productId, binId)` lock ordering.
  - Optimistic `@Version` column as defense in depth.
  - `inventory_idempotency` table with SHA-256 request payload hashing; rejects key reuse with a different payload (`409`).
  - External REST validations (`ExternalReferenceClient`) execute **before** opening locked DB transactions.
- **Reservations**: Full/partial release, consumption, and scheduled expiry (`ReservationExpiryScheduler`). Reservation allocation updates `reserved_quantity` without decrementing physical `on_hand_quantity`.
- **Transfers**: Explicit state machine (`DRAFT → REQUESTED → APPROVED → IN_TRANSIT → PARTIALLY_RECEIVED → COMPLETED`), in-transit quantities excluded from both endpoints until accepted at destination.
- **Reconciliation (`inventory_reconciliations`)**: Read-only audit comparing ledger-derived on-hand and reserved totals against stored balance projections. Never silently overwrites balances.
- **Low-stock policies (`inventory_policies`)**: Bin-level precedence over warehouse-level; emits `StockLow` only on threshold transitions to avoid alert storms.
- **Transactional Outbox (`inventory_outbox_events`)**: At-least-once publishing with exponential retry backoff to `stockflow.inventory.events.v1`.
