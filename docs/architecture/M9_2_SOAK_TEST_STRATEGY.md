# StockFlow M9.2 — Sustained Soak Test Strategy

## Objective
Validate stability, memory behavior, latency percentiles, and zero resource leaks over a **30-minute sustained run** (closing the M9.1 gap where load tiers ran 15 seconds).

## Proposed Script: `performance/scenarios/soak.js`
- Ramp-up: `0 → 25 VUs` over `2m`
- Steady state: `25 VUs` for `26m` (mixed read + light authenticated writes on disposable test SKUs)
- Ramp-down: `25 → 0 VUs` over `2m`
- Thresholds: `http_req_duration p(95)<150ms`, `p(99)<300ms`, `http_req_failed rate<0.005` (0.5%)

## Telemetry to Capture Every 60 Seconds
- `k6`: RPS, P50/P95/P99 latency, error rate
- JVM: heap used/max, GC pause count & duration (`jvm_gc_pause_seconds`)
- MySQL: active/idle/pending HikariCP connections (`hikaricp_connections_*`)
- Kafka: consumer lag per topic/group
- Outbox: pending count and oldest pending event age
- Redis: used memory & connected clients
- Docker: container CPU% & RSS memory (`docker stats --no-stream`)

## Pass Criteria
- Zero OOM kills or unexpected container restarts
- Heap usage returns to a flat sawtooth baseline after GC (no monotonic climb > 15% over steady state)
- HikariCP pending connections remain `0` outside brief spikes
- Error rate `< 0.5%`, P95 `< 150ms`, P99 `< 300ms`
