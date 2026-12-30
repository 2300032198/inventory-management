# StockFlow M9 Load Test Strategy & k6 Plan

## Recommended Tool: `k6` (Open-Source, Local CLI)
| Test Type | VUs | Duration | Primary Target |
|---|---:|---:|---|
| Smoke | 2 | 30s | Zero 5xx across auth, catalog, analytics, notifications |
| Baseline | 10 | 2m | Establish P50/P95/P99 baseline per endpoint |
| Load | 25–50 | 5m | Sustained mixed traffic (80% reads, 20% writes) |
| Stress | Ramp 10→100 | 5m | Identify saturation point (HikariCP / CPU / GC) |
| Spike | 10→80→10 | 3m | Verify Redis rate-limiter & recovery |
| Soak | 15 | 30m | Detect memory leaks or connection leaks |

## Critical Invariants (Correctness > Throughput)
- Zero negative `on_hand_quantity` or `reserved_quantity > on_hand_quantity` under concurrent stock issues/reservations.
- Zero duplicate `stock_ledger` entries for retried `Idempotency-Key` requests.
- Zero duplicate notifications for replayed Kafka events.
