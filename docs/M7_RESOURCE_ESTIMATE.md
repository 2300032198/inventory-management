# StockFlow M7 Resource Estimate (Measured Baseline)

## Measured M6.1 Live Baseline (`docker stats --no-stream`)
Host Docker Desktop VM limit: **`7.654 GiB` RAM**, `10 CPUs` (`aarch64`).

| Container | Measured Memory |
|---|---:|
| `stockflow-mysql` | `543.5 MiB` |
| `stockflow-notification` | `429.8 MiB` |
| `stockflow-po` | `420.0 MiB` |
| `stockflow-inventory` | `416.9 MiB` |
| `stockflow-auth` | `414.4 MiB` |
| `stockflow-supplier` | `408.3 MiB` |
| `stockflow-warehouse` | `381.7 MiB` |
| `stockflow-product` | `359.5 MiB` |
| `stockflow-gateway` | `356.7 MiB` |
| `stockflow-kafka` | `330.6 MiB` |
| `stockflow-discovery` | `277.6 MiB` |
| `stockflow-grafana` | `58.9 MiB` |
| `stockflow-prometheus` | `34.1 MiB` |
| `stockflow-redis` | `10.5 MiB` |
| **Total StockFlow Stack (14 containers)** | **`~4.44 GiB`** |

## Projected M7 Additions (Single-Binary Local Modes)
| Component | Est. RAM | Persistent Volume | Notes |
|---|---:|---|---|
| `grafana/tempo:2.6.1` | `150–250 MiB` | `tempo_data` | Single binary, local disk, 48h retention |
| `grafana/loki:3.1.2` | `180–300 MiB` | `loki_data` | TSDB local store, 7d retention |
| `grafana/promtail:3.1.2` | `40–80 MiB` | none (read-only socket/logs) | Filter to `stockflow-*` only |
| `prom/alertmanager:v0.27.0` | `30–60 MiB` | `alertmanager_data` | Local null/log receiver |
| JVM OTel overhead (9 services) | `~15–25 MiB` each (`~180 MiB` total) | — | Sample rate `1.0` dev / `0.1` prod |
| **Additional M7 Total** | **`~0.6–0.9 GiB`** | **3 new volumes** | |
| **Projected Grand Total (18 containers)** | **`~5.0–5.3 GiB`** | | Fits comfortably in `7.654 GiB` VM (`~2.3 GiB` headroom) |

> **Recommendation:** Increase Docker Desktop memory from `7.65 GiB` to **`8–10 GiB`** only if unrelated containers (e.g., `ecommerce-*`) run concurrently. Set explicit Compose memory limits on `tempo`, `loki`, and `alertmanager`.
