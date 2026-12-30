# M6 Performance Report (Measured Live on Apple Silicon)

## Hardware & Stack
- macOS `15.4.1`, Apple Silicon `arm64`, Docker Desktop `28.3.2` (`10 CPUs`, `7837 MB` RAM)
- Full 12-container StockFlow stack running locally via API Gateway (`http://127.0.0.1:18080`)

## Measured Latency (`GET /api/v1/procurement/analytics`, `n=30`, `errors=0`)
- **P50:** `10.6 ms`
- **P95:** `16.2 ms`
- **P99:** `30.0 ms`

## Single-Request Cold/Warm Gateway Spot Checks
- `POST /api/v1/auth/login`: `319.9 ms` (BCrypt verification + JWT signing)
- `GET /api/v1/products`: `12.0 ms`
- `GET /api/v1/categories`: `10.0 ms`
- `GET /api/v1/suppliers`: `12.2 ms`
- `GET /api/v1/warehouses`: `12.4 ms`
- `GET /api/v1/inventory/balances`: `11.8 ms`
- `GET /api/v1/procurement/analytics`: `27.2 ms` (first call)
- `GET /api/v1/procurement/grns`: `11.2 ms`
- `GET /api/v1/notifications/unread-count`: `17.4 ms`
