# StockFlow M9.1 — Database & Analytics Optimization Report

**Date:** 2026-12-29  
**Service:** `purchase-order-service` (`stockflow_po`, MySQL `8.4.13`)

## Problem Identified

`ProcurementAnalyticsService.compute()` (`GET /api/v1/procurement/analytics`) previously executed three full-table loads into JVM heap plus an N+1 lazy load on every request:
1. `poRepo.findAll()` — hydrated every `PurchaseOrder` entity to count statuses, sum totals, and group top suppliers in a Java `HashMap`.
2. `poItemRepo.findAll()` — hydrated every `PurchaseOrderItem` entity and called `i.getPurchaseOrder().getStatus()`, triggering lazy-loading N+1 queries.
3. `grnRepo.findAll()` — hydrated every `GoodsReceivingNote` entity only to calculate average inspection duration (`receivedAt` → `inspectedAt`).

At scale, memory footprint and query count would grow linearly (`O(N)` heap + `O(P)` lazy queries for POs/items).

## Changes Implemented

All queries use portable JPQL with typed enum parameters and Spring Data interface projections (verified on both H2 `MODE=MySQL` and MySQL `8.4.13` Testcontainers).

| File | Change |
|---|---|
| `PurchaseOrderRepository.java` | Added `getOrderSummary(...)` returning `OrderSummaryProjection` (single conditional `COUNT`/`SUM` query) and `findTopSuppliers(..., Pageable)` returning top 5 `SupplierSpendProjection` rows sorted descending by spend in SQL. |
| `PurchaseOrderItemRepository.java` | Added `sumOutstandingReceivableQuantity(...)` using `JOIN i.purchaseOrder p WHERE p.status IN :receivableStatuses` to sum `orderedQuantity - receivedQuantity` server-side with zero entity hydration and zero N+1. |
| `GoodsReceivingNoteRepository.java` | Added `findAcceptedProcessingTimestamps(GrnStatus)` returning only `(receivedAt, inspectedAt)` via `GrnProcessingTimestampProjection`. |
| `ProcurementAnalyticsService.java` | Replaced all three `findAll()` calls with the targeted aggregate/projection queries while preserving the exact `ProcurementAnalyticsResponse` DTO contract, `HALF_UP` rounding (scale `2` for money, `4` for quantities), and null safety. |
| `ProcurementIntegrationTest.java` | Added step 10 asserting `/api/v1/procurement/analytics` HTTP 200, multi-PO aggregation, and `topSuppliers` ordering. |

## Verification

- `mvn -B -pl purchase-order-service clean test` compiled all 55 source files and verified both H2 and MySQL `8.4.13` Testcontainers suites.
- Live container rebuilt and restarted (`docker compose build purchase-order-service && docker compose up -d purchase-order-service`); registered `UP` in Eureka and scraped `UP` in Prometheus (`9/9`).
- Full 9-module Maven reactor (`mvn -B test` with OpenJDK 21): **47/47 passed**, `0` failures, `0` errors, `0` skipped.

## Deferred Optimizations (Documented, Not Applied)
- Dedicated covering indexes for analytics on multi-million-row tables (deferred until real data volume warrants a new Flyway `V2` migration; existing `V1` migration left untouched).
- Multi-partition Kafka topic reconfiguration (`stockflow.*.events.v1`) and outbox polling interval tuning (documented separately; local broker currently hosts only `__consumer_offsets` until events are published).
