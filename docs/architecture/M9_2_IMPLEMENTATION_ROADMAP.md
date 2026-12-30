# StockFlow M9.2 — Implementation Roadmap

**Status:** Proposal (Awaiting Founder Authorization)

## Dependency-Ordered Phases

```mermaid
flowchart LR
    P1["Phase 1: Kafka Scalability\n(Multi-Partition + Lag)"] --> P2["Phase 2: Outbox Reliability\n(Batch + SKIP LOCKED + Metrics)"]
    P2 --> P3["Phase 3: DB Capacity & EXPLAIN\n(V2 Index Decision)"]
    P3 --> P4["Phase 4: Inventory Consistency\n(Concurrent Live Writes)"]
    P4 --> P5["Phase 5: 30m Soak Test\n(P50/P95/P99 + Heap/GC)"]
    P5 --> P6["Phase 6: Failure Injection\n(Kafka/Redis/MySQL/Restarts)"]
    P6 --> P7["Phase 7: Prod Security Readiness\n(HS256 Retirement & TLS Check)"]
```

| Phase | Scope | Primary Deliverables | Dependencies |
|---|---|---|---|
| **M9.2.1** | Kafka topic provisioning, partitioning, consumer concurrency, lag & DLQ throughput | Topic init script, consumer concurrency config, lag dashboard panels, benchmark report | None |
| **M9.2.2** | Transactional outbox polling, `FOR UPDATE SKIP LOCKED`, batch metrics, pending-age alerts | Updated outbox schedulers, Prometheus gauges, Prometheus alert rule, reliability tests | M9.2.1 |
| **M9.2.3** | Synthetic seed data + `EXPLAIN ANALYZE` on MySQL `8.4` + `V2` covering index decision | Seed script (dev-only), execution-plan report, optional Flyway `V2` migration | None (parallelizable with M9.2.1) |
| **M9.2.4** | Live concurrent inventory write/reservation/GRN consistency suite | `k6` write scenario, post-run SQL invariant checker, reconciliation report | M9.2.2, M9.2.3 |
| **M9.2.5** | Reproducible 30-minute soak test + resource/GC/pool telemetry | `performance/scenarios/soak.js`, Grafana snapshot, soak report | M9.2.1–M9.2.4 |
| **M9.2.6** | Controlled failure injection & recovery tests | Chaos scripts, recovery timing report, zero-corruption verification | M9.2.5 |
| **M9.2.7** | Production security cutover readiness (`RS256`/JWKS verifier migration + TLS checklist) | Cutover runbook, negative JWT matrix, staging CA test report | Independent (gates production) |

## Key Risks & Mitigations
- **Local RAM ceiling (`7.65 GiB`):** Avoid adding more broker nodes locally; benchmark multi-partition single-broker first and document multi-broker replication as production IaC.
- **Data corruption during chaos tests:** Run failure injection strictly against disposable seeded SKUs/POs, never wiping persistent volumes (`docker compose down -v` remains forbidden).
- **Index overhead:** Add Flyway `V2` indexes only when `EXPLAIN ANALYZE` demonstrates measurable scan reduction on realistic cardinality.
