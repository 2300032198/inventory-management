# StockFlow M8.1 Network Segmentation & Promtail Security Plan

## Target 4-Network Topology
| Network | Attached Services | Purpose |
|---|---|---|
| `edge` | `api-gateway` | Host-facing ingress (`127.0.0.1:18080`) |
| `app` | `api-gateway`, `discovery-server`, all 7 domain services | Service discovery & REST calls |
| `data` (`internal: true`) | `mysql`, `redis`, `kafka`, all 7 domain services (`redis` also on `api-gateway`) | Zero direct access from `edge` or monitoring |
| `observability` | `prometheus`, `grafana`, `tempo`, `loki`, `promtail`, `alertmanager`, all 9 services | Internal scrape, OTLP push, alert routing |

## Promtail Security (Socket-Free Options)
| Option | Security | Tradeoff | Recommendation |
|---|---|---|---|
| Direct `/var/run/docker.sock:ro` | Weak (exposes inspect API) | Simple | **Replace** |
| Read-only `docker-socket-proxy` (`CONTAINERS=1`, `INFO=1`, all writes `0`) | Strong | +1 tiny container (`~20 MiB`) | **Recommended for Docker Compose** |
| Loki Docker Logging Driver plugin | Strongest (no socket mount) | Requires plugin install per host | Best for dedicated Linux hosts |

> Preserves all Loki labels (`service`, `container`, `level`) and `traceId` → Tempo correlation.
