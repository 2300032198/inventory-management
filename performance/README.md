# StockFlow Performance Testing (`k6`)

Uses `grafana/k6:0.54.0` via Docker (zero paid services, zero host install required).

## Quick Run
```bash
docker run --rm -i \
  -e BASE_URL=http://host.docker.internal:18080 \
  -e SF_EMAIL="$INITIAL_ADMIN_EMAIL" \
  -e SF_PASSWORD="$INITIAL_ADMIN_PASSWORD" \
  -v "$(pwd)/performance:/perf:ro" \
  grafana/k6:0.54.0 run /perf/scenarios/smoke.js
```

## Scenarios
- `scenarios/smoke.js` — 1 VU availability & auth check
- `scenarios/load.js` — configurable `VUS` / `DURATION` mixed read workload (`10`, `25`, `50` VUs)

> Never print or commit credentials, tokens, or raw auth headers inside `results/`.
