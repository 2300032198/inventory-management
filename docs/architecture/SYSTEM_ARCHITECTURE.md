# System Architecture — StockFlow

## High-Level Architecture

```mermaid
flowchart LR
    Client["React SPA (Vite / TypeScript)\n:5173"]
    GW["API Gateway\n(Spring Cloud Gateway)\n:8080"]
    Eureka["Discovery Server\n(Eureka)\n:8761"]
    Auth["AuthService\n(Spring Boot + Security)\n:8081"]
    Product["ProductService\n(M2 Planned)"]
    Inventory["InventoryService\n(Future)"]
    PO["PurchaseOrderService\n(Future)"]
    Notif["NotificationService\n(Future)"]

    MySQL_Auth[("MySQL 8.4\nstockflow_auth")]
    MySQL_Prod[("MySQL 8.4\nstockflow_product")]
    MySQL_Inv[("MySQL 8.4\nstockflow_inventory")]
    Redis[("Redis 7.4\nRate Limit & Cache")]
    Kafka[["Apache Kafka (KRaft)\nEvent Backbone"]]

    Client -->|"HTTPS / JSON + HttpOnly Cookie"| GW
    GW <-->|"Register & Discover"| Eureka
    Auth <-->|"Register & Heartbeat"| Eureka
    GW -->|"lb://AUTH-SERVICE"| Auth
    GW -.->|"Planned"| Product
    GW -.->|"Planned"| Inventory
    GW -.->|"Planned"| PO
    GW <-->|"Rate Limiter"| Redis

    Auth --> MySQL_Auth
    Product -.-> MySQL_Prod
    Inventory -.-> MySQL_Inv
    Auth -.->|"Future: Auth/Audit Events"| Kafka
    Inventory -.->|"Stock Events"| Kafka
    PO -.->|"PO Events"| Kafka
    Kafka -.-> Notif
```

## Authentication & Token Lifecycle Flow

```mermaid
sequenceDiagram
    participant UI as React SPA
    participant GW as API Gateway
    participant Auth as AuthService
    participant DB as MySQL (stockflow_auth)

    UI->>GW: POST /api/v1/auth/login (email, password)
    GW->>GW: Assign X-Correlation-Id & apply rate limit
    GW->>Auth: Forward to lb://AUTH-SERVICE
    Auth->>DB: Load user + roles + permissions
    Auth->>Auth: Verify BCrypt hash & active status
    Auth->>DB: Store SHA-256 hash of refresh token
    Auth->>DB: Insert LOGIN_SUCCESS audit log
    Auth-->>GW: 200 OK (accessToken JSON + Set-Cookie refresh_token HttpOnly)
    GW-->>UI: 200 OK (accessToken in memory, cookie stored by browser)

    UI->>GW: GET /api/v1/auth/me (Authorization: Bearer <accessToken>)
    GW->>GW: Validate JWT signature & expiration
    GW->>GW: Strip untrusted X-User-* headers, set trusted claims
    GW->>Auth: Forward with Bearer token & trusted headers
    Auth->>Auth: Validate JWT & build SecurityContext
    Auth-->>UI: 200 OK (user profile, roles, permissions)

    UI->>GW: POST /api/v1/auth/refresh (HttpOnly refresh_token cookie)
    GW->>Auth: Forward refresh request
    Auth->>DB: Lookup SHA-256(refresh_token), check revoked & expired
    Auth->>DB: Mark old token revoked, save rotated token hash
    Auth-->>UI: 200 OK (new accessToken + rotated HttpOnly cookie)
```

## Deployment Architecture (Docker Compose Local Stack)

```mermaid
flowchart TB
    subgraph Network["stockflow-network (bridge)"]
        mysql["mysql:8.4\nVolumes: mysql_data"]
        kafka["apache/kafka:3.9.0 (KRaft)\nVolumes: kafka_data"]
        redis["redis:7.4-alpine\nVolumes: redis_data"]
        eureka["discovery-server :8761"]
        auth["auth-service :8081"]
        gw["api-gateway :8080"]
    end

    auth -->|depends_on healthy| mysql
    auth -->|depends_on healthy| eureka
    gw -->|depends_on healthy| eureka
    gw -->|depends_on healthy| redis
    gw -->|depends_on healthy| auth
```

## Core Architectural Principles
1. **Database-per-service ownership**: Each service owns its logical MySQL database. No cross-service SQL joins or shared tables.
2. **Defense in depth**: Both the API Gateway and downstream resource services validate JWT tokens independently. Calling a service directly cannot bypass authentication.
3. **Zero distributed transactions**: Future cross-service workflows (e.g., PO receiving updating Inventory) will use Kafka events and transactional outbox / idempotent consumers rather than 2PC.
4. **Environment-driven configuration**: Secrets, CORS origins, cookie flags, token TTLs, and service URIs are externalized via environment variables.
5. **Failure isolation**: Health checks (`actuator/health`), timeouts, and correlation IDs enable predictable failure handling and debugging.
