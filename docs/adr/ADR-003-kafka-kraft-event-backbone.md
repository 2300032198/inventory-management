# ADR-003: Apache Kafka in KRaft Mode

- **Status**: Accepted
- **Date**: 2026-12-28

## Context
Upcoming milestones (M2+) require durable, ordered event streaming for stock movements, low-stock alerts, purchase-order lifecycle events, and notifications.

## Decision
Deploy Apache Kafka `3.9.0` in **KRaft mode** (combined broker + controller for local dev) without ZooKeeper.

## Consequences
- **Positive**: Simpler container topology, lower memory footprint, aligns with modern Kafka architecture.
- **Trade-offs**: Production deployments should separate controller quorum nodes from broker nodes.
