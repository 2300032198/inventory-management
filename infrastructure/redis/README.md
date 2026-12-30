# Redis Configuration

Redis `7.4-alpine` is provisioned for:
- **M1**: API Gateway distributed rate limiting (`RequestRateLimiter`).
- **Future**: Hot read caching for catalog/warehouse lookups.

Append-only persistence (`--appendonly yes`) is enabled via Docker Compose volume `redis_data`.
