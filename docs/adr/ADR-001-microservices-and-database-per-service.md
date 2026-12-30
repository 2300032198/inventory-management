# ADR-001: Microservices Architecture & Database-per-Service

- **Status**: Accepted
- **Date**: 2026-12-28

## Context
StockFlow is a long-term enterprise inventory and warehouse management platform spanning identity, catalog, suppliers, warehouses, inventory, purchase orders, and notifications.

## Decision
Use a Spring Boot microservices architecture where each bounded context owns its own logical MySQL 8.4 database (`stockflow_auth`, `stockflow_product`, etc.). Cross-service reads use APIs or local projections; cross-service writes use asynchronous domain events over Kafka rather than distributed 2PC transactions.

## Consequences
- **Positive**: Clear ownership, independent deployments, independent schema evolution via Flyway, reduced blast radius.
- **Trade-offs**: Higher operational setup (mitigated with Docker Compose and Eureka) and eventual consistency for cross-domain workflows.
