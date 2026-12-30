# Microservices Design — StockFlow

## Service Catalog

| Service | Status | Port | Logical DB | Responsibility |
|---|---|---|---|---|
| `discovery-server` | **M1 Implemented** | `8761` | None | Spring Cloud Netflix Eureka service registry & health monitoring |
| `api-gateway` | **M1 Implemented** | `8080` | None | Edge routing, JWT validation, correlation IDs, rate limiting, CORS, unified error handling |
| `auth-service` | **M1 Implemented** | `8081` | `stockflow_auth` | Users, roles, permissions, BCrypt auth, JWT issuing, refresh rotation, audit logs |
| `product-service` | M2 Planned | `8082` | `stockflow_product` | Product catalog, SKUs, categories, units of measure, barcodes |
| `supplier-service` | Planned | `8083` | `stockflow_supplier` | Supplier master data, contacts, lead times, SLA metrics |
| `warehouse-service` | Planned | `8084` | `stockflow_warehouse` | Warehouses, zones, aisles, racks, bins, capacity rules |
| `inventory-service` | Planned | `8085` | `stockflow_inventory` | Real-time stock balances, reservations, adjustments, movements |
| `purchase-order-service` | Planned | `8086` | `stockflow_po` | Purchase orders, approvals, goods receiving notes (GRN) |
| `notification-service` | Planned | `8087` | `stockflow_notification` | Event-driven alerts (low stock, PO status, security events) |

## Future Event Architecture (Apache Kafka KRaft)
Topics reserved in `infrastructure/kafka/topics.md`:
- `stockflow.auth.events.v1` — login failures, account disabled, role changes
- `stockflow.product.events.v1` — product created/updated/deactivated
- `stockflow.inventory.events.v1` — stock received, adjusted, reserved, low-stock threshold breached
- `stockflow.po.events.v1` — purchase order submitted, approved, received

## Redis Usage
- **M1**: API Gateway rate-limiting backing store (with safe in-memory local fallback when configured for standalone tests).
- **Future**: Hot read caching for product catalog lookups, token revocation fast-path bloom/denylist if access token TTLs ever increase.

## Failure Handling Strategy
- **Gateway → Downstream unavailable**: Return `503 Service Unavailable` with correlation ID and structured error JSON.
- **Eureka temporary outage**: Clients retain cached registry entries until heartbeats recover.
- **DB startup race**: Docker Compose health checks + `depends_on: condition: service_healthy`.
- **Poison messages (future Kafka)**: Dead-letter topics (`*.dlq`) with retry backoff and idempotency keys.
