# API Design & Gateway Routing — StockFlow

## Gateway Routing Table

| Path Pattern | Target Service | Auth Required | Notes |
|---|---|---|---|
| `POST /api/v1/auth/login` | `lb://AUTH-SERVICE` | Public | Email/password login; sets HttpOnly refresh cookie |
| `POST /api/v1/auth/refresh` | `lb://AUTH-SERVICE` | Cookie required | Rotates refresh token & issues new access token |
| `POST /api/v1/auth/logout` | `lb://AUTH-SERVICE` | Public/Cookie | Revokes refresh token if present & clears cookie |
| `GET /api/v1/auth/me` | `lb://AUTH-SERVICE` | **Bearer JWT** | Returns current authenticated user profile |
| `GET /api/v1/auth/admin/users` | `lb://AUTH-SERVICE` | **Bearer JWT + `ROLE_ADMIN`** | Foundation endpoint demonstrating RBAC/permission check |
| `/actuator/health` | Local / Gateway | Public | Health check endpoint |
| `/api/v1/products/**` | `lb://PRODUCT-SERVICE` | **Bearer JWT** | **M2 Active**: Product CRUD, SKU/barcode lookup, search/filter/paginate, image metadata/upload |
| `/api/v1/categories/**` | `lb://PRODUCT-SERVICE` | **Bearer JWT** | **M2 Active**: Category CRUD, hierarchy tree, category products |
| `/api/v1/suppliers/**` | `lb://SUPPLIER-SERVICE` | **Bearer JWT** | **M3 Active**: Supplier CRUD, status transitions, addresses, contacts, product mappings |
| `/api/v1/warehouses/**` | `lb://WAREHOUSE-SERVICE` | **Bearer JWT** | **M3 Active**: Warehouses, 6-level hierarchy, canonical location-path & barcode lookups |
| `/api/v1/inventory/**` | `lb://INVENTORY-SERVICE` | **Bearer JWT** | **M4 Active**: Balances, ledger, receipts, issues, adjustments, reservations, transfers, reconciliation, policies |

## Standard Error Response Format
All errors from both Gateway and AuthService share a consistent JSON structure:
```json
{
  "timestamp": "2026-12-28T04:45:00Z",
  "status": 401,
  "error": "Unauthorized",
  "code": "AUTH_INVALID_TOKEN",
  "message": "Access token is missing, invalid, or expired.",
  "path": "/api/v1/auth/me",
  "correlationId": "b9f4e2c1-..."
}
```

## Correlation ID Propagation
- Incoming requests with `X-Correlation-Id` preserve it; otherwise the Gateway generates a UUID v4.
- Downstream services include it in responses, MDC logs, and `auth_audit_logs`.

## Security Header Handling at Gateway
Before forwarding to any downstream service, the Gateway strips any client-supplied:
- `X-User-Id`
- `X-User-Email`
- `X-User-Roles`
- `X-User-Permissions`
and populates them strictly from the validated JWT claims.
