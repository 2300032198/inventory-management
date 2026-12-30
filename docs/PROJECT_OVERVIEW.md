# Project Overview — StockFlow

## Vision
**StockFlow** is an enterprise-grade, event-driven **Smart Inventory & Warehouse Management Platform** engineered for scalability, auditability, and operational reliability.

## Problem Statement
Growing distribution and retail organizations struggle with fragmented spreadsheets, delayed stock visibility, un-audited manual adjustments, and brittle monolithic inventory systems. StockFlow solves this with:
- Domain-aligned microservices with strict data ownership.
- Real-time stock movement events over Apache Kafka (KRaft).
- Strong identity, RBAC/permission enforcement, and audit trails from day one.
- Clean, accessible React + TypeScript operator UI.

## Target Users & Roles
| Role | Responsibility |
|---|---|
| `ROLE_ADMIN` | System administration, user/role management, full platform access |
| `ROLE_WAREHOUSE_MANAGER` | Warehouse operations, stock transfers, approvals, inventory audits |
| `ROLE_INVENTORY_CLERK` | Receiving shipments, stock counts, bin updates |
| `ROLE_PROCUREMENT_OFFICER` | Supplier management, purchase orders, replenishment |
| `ROLE_VIEWER` | Read-only operational dashboards and reports |

## Environment Audit Summary (M1 Baseline)
Audited on `2026-12-28`:
- **Workspace**: `/Users/ganeshnukavarapu/Desktop/Inventory Management` (empty, dedicated directory)
- **OS**: macOS 15.4.1 (Darwin 24.4.0, Apple Silicon `arm64`)
- **Java**: OpenJDK `25.0.3` default; **OpenJDK `21.0.9`** installed at `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`
- **Maven**: Apache Maven `3.9.11`
- **Node.js / npm**: Node `v22.18.0`, npm `10.9.3`
- **Docker**: Docker `28.3.2` (CLI installed; `docker-compose` binary at `/usr/local/bin/docker-compose`; Docker daemon socket restricted inside automated sandbox)
- **Git**: Apple Git `2.39.5` (repository not yet initialized; no commits performed)

## Version Compatibility Matrix
| Technology | Pinned Version | Notes |
|---|---|---|
| Java | `21` (LTS) | Target & release version in Maven parent POM |
| Spring Boot | `3.4.12` | Official GA match for Spring Cloud `2024.0.3` |
| Spring Cloud | `2024.0.3` (Moorgate) | Gateway, Eureka Server/Client, LoadBalancer |
| JJWT | `0.12.6` | HS256/HS512 signed JWT creation & verification |
| MySQL | `8.4` | Logical database per service |
| Apache Kafka | `3.9.0` (KRaft) | No ZooKeeper required |
| Redis | `7.4-alpine` | Rate limiting & future distributed caching |
| Flyway | Managed by Boot 3.4.12 | Versioned schema migrations per service |
| React / TypeScript / Vite | React `18.3` / TS `5.6` / Vite `6.x` | Modern SPA stack |
| Tailwind CSS | `3.4.x` | Utility-first enterprise design system |
