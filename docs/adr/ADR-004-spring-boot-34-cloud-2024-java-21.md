# ADR-004: Java 21, Spring Boot 3.4.12, and Spring Cloud 2024.0.3

- **Status**: Accepted
- **Date**: 2026-12-28

## Context
The platform requires a stable, mutually compatible LTS Java, Spring Boot, and Spring Cloud baseline.

## Decision
Pin **Java 21 (LTS)**, **Spring Boot `3.4.12`**, and **Spring Cloud `2024.0.3` (Moorgate)**. Spring Cloud `2024.0.3` was released on December 12, 2025 targeting Spring Boot `3.4.12`. Manage versions centrally in `backend/pom.xml`.

## Consequences
- **Positive**: Verified dependency compatibility, predictable builds, full support for virtual threads and modern Java 21 features.
- **Trade-offs**: Local environments with JDK 25 as default must explicitly set `JAVA_HOME` to JDK 21 when running Maven.
