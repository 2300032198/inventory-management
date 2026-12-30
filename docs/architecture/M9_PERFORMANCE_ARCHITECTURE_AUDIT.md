# StockFlow M9 Performance Architecture Audit (Phase 0)
**Date:** 2026-12-29  
**Baseline:** M1–M8.1 (19 containers, Java 21, Spring Boot `3.4.12`, MySQL `8.4.13`, Kafka `3.9.0` KRaft)

## Scope Inspected
- **Edge:** `api-gateway` (WebFlux/Netty, Redis token-bucket rate limiter, 20 req/s replenish, burst 40).
- **Domain Services:** 7 Spring Boot servlet services with default HikariCP pool (`max=10`) and `open-in-view=false`.
- **Inventory Core:** Pessimistic write locks (`FOR UPDATE`) on `inventory_balances`, immutable `stock_ledger`, `Idempotency-Key` SHA-256 checks.
- **Procurement:** Row-locked sequence allocation (`procurement_sequences`), `@Version` optimistic locking on PO approvals, synchronous `RestClient` validations before DB transactions.
- **Messaging:** Transactional outbox (`@Scheduled` 5s polling, batch 50) + single-partition Kafka topics + idempotent consumer inbox (`notification-service`).

## Observed Bottleneck Candidates (Do NOT optimize blindly — measure first)
1. Single-partition Kafka topics cap parallel consumer scaling at 1 active consumer per group.
2. Outbox schedulers poll on fixed 5s intervals (acceptable for correctness, adds up to 5s event latency).
3. `ProcurementAnalyticsService.compute()` calls `findAll()` in memory — candidate for SQL `GROUP BY` / date-range aggregation under large PO volumes (>10k rows).
4. `api-gateway` Redis rate limiter (`20 req/s`) will intentionally throttle high-rate k6 tests unless tuned per environment.
