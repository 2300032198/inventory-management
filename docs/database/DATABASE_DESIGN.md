# Database Design — StockFlow

## Database Ownership Strategy
Each microservice owns its own logical MySQL 8.4 database initialized by `infrastructure/mysql/init-databases.sql`:
- `stockflow_auth` → `auth-service` (**M1 Implemented**)
- `stockflow_product` → `product-service` (**M2 Implemented** — `V1__init_product_schema.sql`: `categories`, `products`, `outbox_events`)
- `stockflow_supplier` → `supplier-service` (**M3 Implemented** — `V1__init_supplier_schema.sql`: `suppliers`, `supplier_addresses`, `supplier_contacts`, `supplier_products`, `outbox_events`)
- `stockflow_warehouse` → `warehouse-service` (**M3 Implemented** — `V1__init_warehouse_schema.sql`: `warehouses`, `zones`, `aisles`, `racks`, `shelves`, `bins`, `outbox_events`)
- `stockflow_inventory` → `inventory-service` (**M4 Implemented** — `V1__init_inventory_schema.sql`: `inventory_balances`, `stock_ledger`, `inventory_reservations`, `inventory_reservation_items`, `stock_transfers`, `stock_transfer_items`, `inventory_policies`, `inventory_reconciliations`, `inventory_idempotency`, `inventory_outbox_events`)
- `stockflow_po` → `purchase-order-service` (Planned)
- `stockflow_notification` → `notification-service` (Planned)

## AuthService ER Diagram (`stockflow_auth`)

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    ROLES ||--o{ ROLE_PERMISSIONS : grants
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : included_in
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ AUTH_AUDIT_LOGS : triggers

    USERS {
        varchar(36) id PK
        varchar(255) email UK
        varchar(255) password_hash
        varchar(100) first_name
        varchar(100) last_name
        varchar(20) status
        timestamp created_at
        timestamp updated_at
    }
    ROLES {
        bigint id PK
        varchar(64) name UK
        varchar(255) description
    }
    PERMISSIONS {
        bigint id PK
        varchar(100) name UK
        varchar(255) description
    }
    USER_ROLES {
        varchar(36) user_id PK,FK
        bigint role_id PK,FK
    }
    ROLE_PERMISSIONS {
        bigint role_id PK,FK
        bigint permission_id PK,FK
    }
    REFRESH_TOKENS {
        varchar(36) id PK
        varchar(36) user_id FK
        varchar(64) token_hash UK
        varchar(36) family_id
        timestamp expires_at
        boolean revoked
        timestamp revoked_at
        varchar(36) replaced_by_id
        varchar(64) client_ip
        varchar(255) user_agent
        timestamp created_at
    }
    AUTH_AUDIT_LOGS {
        bigint id PK
        varchar(36) user_id FK
        varchar(255) email
        varchar(50) event_type
        boolean success
        varchar(64) client_ip
        varchar(255) user_agent
        varchar(255) failure_reason
        varchar(64) correlation_id
        timestamp created_at
    }
```

## Flyway Migrations (`auth-service`)
- `V1__init_auth_schema.sql`: Creates all tables, primary keys, foreign keys, unique constraints, and indexes.
- `V2__seed_roles_and_permissions.sql`: Seeds default roles (`ROLE_ADMIN`, `ROLE_WAREHOUSE_MANAGER`, `ROLE_INVENTORY_CLERK`, `ROLE_PROCUREMENT_OFFICER`, `ROLE_VIEWER`), permissions, and role-permission mappings. (No default users or hardcoded passwords are seeded.)
