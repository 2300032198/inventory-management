# Technical Decisions Summary — StockFlow

| ID | Decision | Status | Summary |
|---|---|---|---|
| ADR-001 | Microservices & Database-per-Service | Accepted | Each domain service owns a separate logical MySQL database; no shared joins or 2PC. |
| ADR-002 | Short-lived JWT + HttpOnly Refresh Rotation | Accepted | 15-min HS256 JWT stored in React memory; 7-day opaque refresh token hashed (SHA-256) in DB and delivered via HttpOnly cookie with family replay detection. |
| ADR-003 | Apache Kafka in KRaft Mode | Accepted | Eliminates ZooKeeper operational complexity while providing an event backbone for M2+ services. |
| ADR-004 | Java 21 + Spring Boot 3.4.12 + Spring Cloud 2024.0.3 | Accepted | Official GA compatibility pairing on LTS Java 21. |

## Strict Backend Technology Standard
All current and future StockFlow backend services (`auth-service`, `product-service`, `supplier-service`, `warehouse-service`, `inventory-service`, `purchase-order-service`, `notification-service`, plus `discovery-server` and `api-gateway`) **must** use:
- **Java 21**, **Spring Boot 3.4.12**, **Spring Cloud 2024.0.3**
- **Spring Security**, **Spring Data JPA**, **Hibernate**
- **Spring Cloud Gateway**, **Spring Cloud Netflix Eureka**
- **Maven**, **MySQL 8.4**, **Flyway**

Prohibited for backend services: Node.js, Express.js, Python backend frameworks, and MongoDB as a replacement for MySQL. React + TypeScript remains the frontend stack.

Detailed records live in [`docs/adr/`](adr/).
