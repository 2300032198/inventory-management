# warehouse-service — Warehouse & Location Hierarchy (M3)

Spring Boot `3.4.12` microservice (Java `21`, port `8084`) owning the `stockflow_warehouse` MySQL 8.4 database.

## Scope Boundary
`warehouse-service` owns **physical storage infrastructure and capacity metadata only**. It does **not** store inventory quantities, reservations, or stock movements (owned by the future `inventory-service`).

## Hierarchy
`Warehouse → Zone → Aisle → Rack → Shelf → Bin`
- Canonical readable bin location paths (e.g., `WH01-Z01-A03-R02-S04-B015`) alongside stable UUID primary keys.
- Bulk hierarchy retrieval (`GET /api/v1/warehouses/{id}/hierarchy`) loads each level via batched `IN` queries (no N+1).
- Safe deactivation guards prevent deactivating parents with active children.
- Lookup contracts for future `inventory-service`: `/locations/by-path/{locationPath}` and `/locations/by-barcode/{barcode}`.
- **Transactional Outbox** (`outbox_events`) publishing versioned events (`WarehouseCreated`, `WarehouseUpdated`, `WarehouseStatusChanged`, `ZoneCreated`, `AisleCreated`, `RackCreated`, `ShelfCreated`, `BinCreated`, `LocationStatusChanged`) to `stockflow.warehouse.events.v1`.
