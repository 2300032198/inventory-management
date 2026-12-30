# StockFlow M9.2 — Architecture Audit

**Milestone:** M9.2 — Distributed Systems Scalability, Resilience & Capacity Validation  
**Status:** Planning Complete (Implementation NOT Started)  
**Date:** 2026-12-30

## Verified Baseline Entering M9.2

- 9 Spring Boot `3.4.12` / Java 21 microservices + React/TypeScript/Vite frontend.
- 19 Docker Compose containers running on 6 segmented networks (`edge`, `app`, `data`, `redis_net`, `observability`, `socket_proxy_net`).
- Backend Maven reactor: **47/47** tests passed (`0` skipped, incl. MySQL `8.4.13` Testcontainers).
- Frontend: **11/11** files (**16/16** Vitest tests), `typecheck`, `lint`, `vite build` green.
- M9.1 `k6` 15-second benchmarks: `25 VU` avg `10.72ms`, P95 `24.16ms` (`114.45 req/s`, `0.00%` errors); `50 VU` avg `9.76ms`, P95 `24.17ms` (`229.95 req/s`, `0.00%` errors).
- M9.1 refactor eliminated `findAll()` and N+1 lazy loading from `ProcurementAnalyticsService.compute()`.

## Remaining Gaps Identified

| Area | Current Evidence | Gap |
|---|---|---|
| **Kafka Topology** | Local broker (`stockflow-kafka`) lists only `__consumer_offsets` until events are published; single-node KRaft defaults to 1 partition. | No explicit multi-partition topic provisioning, consumer concurrency tuning, or lag benchmarks. |
| **Transactional Outbox** | Fixed polling interval (~5s) single-publisher schedulers in `product`, `supplier`, `warehouse`, `inventory`, and `purchase-order` services. | No `SKIP LOCKED` multi-replica safety, dynamic backoff, batch metrics, or pending-age alerting. |
| **Sustained Capacity** | `k6` runs cover 15-second tiers (`1`, `10`, `25`, `50` VUs). | No 30-minute sustained soak test capturing heap/GC/HikariCP/Kafka lag/Redis memory trends. |
| **Failure Injection** | Individual restarts verified for `tempo`, `loki`, `alertmanager`, `auth-service`, `purchase-order-service`. | No systematic chaos testing for Kafka/Redis/MySQL outages, gateway restart under load, or injected downstream latency. |
| **Inventory Consistency** | Pessimistic locking tested via JUnit & MySQL `8.4.13` Testcontainers. | No multi-VU live concurrent write/reservation/GRN validation under load. |
| **Database Capacity** | `stockflow_po` Flyway `V1` schema only; dev dataset is small. | No `EXPLAIN ANALYZE` execution plans on realistic row volumes (10k–100k+ POs) before adding `V2` covering indexes. |
| **Production Security** | Persistent RSA-2048 JWKS (`kid: sf-rsa-97a387919bb3`) live; `docker-compose.prod-tls.yml` validated. | `HS256` fallback still active pending full `RS256`/JWKS verifier cutover; real CA-signed MySQL TLS & Kafka `SASL_SSL` certificates deferred to production PKI. |
