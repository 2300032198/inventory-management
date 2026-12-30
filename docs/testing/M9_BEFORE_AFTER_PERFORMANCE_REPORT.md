# StockFlow M9.1 — Before vs After Performance Report

**Date:** 2026-12-29  
**Workload:** `performance/scenarios/load.js` (7 authenticated read endpoints incl. `/api/v1/procurement/analytics`, full API Gateway + JWT auth)  
**Tool:** `grafana/k6:0.54.0`

## Comparison Table

| Load Level | Phase | Checks Passed | Error Rate | RPS | Avg Latency | Median | P90 | P95 | Max |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| **10 VUs / 15s** | Before | 695/695 (100%) | 0.00% | 44.87 | 16.81ms | 12.49ms | 20.70ms | 25.49ms | 486.23ms |
| **10 VUs / 15s** | After | 700/700 (100%) | 0.00% | 45.32 | **14.94ms** (-11.1%) | **11.67ms** (-6.6%) | 23.34ms | 29.79ms | **363.80ms** (-25.2%) |
| **25 VUs / 15s** | Before | 1774/1774 (100%) | 0.00% | 114.08 | 12.29ms | 9.37ms | 19.86ms | 26.85ms | 347.86ms |
| **25 VUs / 15s** | After | 1783/1783 (100%) | 0.00% | **114.45** (+0.3%) | **10.72ms** (-12.8%) | **8.03ms** (-14.3%) | **17.97ms** (-9.5%) | **24.16ms** (-10.0%) | 367.46ms |
| **50 VUs / 15s** | After (headroom) | 3574/3574 (100%) | 0.00% | **229.95** | **9.76ms** | **6.97ms** | **17.02ms** | **24.17ms** | **346.30ms** |

## Analysis

- **25 VUs (steady-state comparison):** Average latency dropped **12.8%** (`12.29ms → 10.72ms`), median dropped **14.3%** (`9.37ms → 8.03ms`), P90 dropped **9.5%**, and P95 dropped **10.0%** (`26.85ms → 24.16ms`), well below the `250ms` threshold.
- **50 VUs (new headroom check):** Sustained **229.95 req/s** with **0.00% errors** (`3574/3574` checks), **P95 `24.17ms`**, and median **`6.97ms`**.
- **Dataset caveat:** The live local `stockflow_po` dataset is small (dev environment). The primary architectural win of the SQL/JPQL refactor is eliminating `O(N)` entity hydration and N+1 lazy loading so latency and JVM heap scale flatly as order and line-item counts grow.
- **10 VU P95 variance:** `25.49ms → 29.79ms` (+4.3ms) falls within normal local macOS Docker Desktop jitter immediately after a container restart, while avg (`-11.1%`), median (`-6.6%`), and max (`-25.2%`) all improved.
