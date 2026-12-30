# supplier-service — Supplier Management (M3)

Spring Boot `3.4.12` microservice (Java `21`, port `8083`) owning the `stockflow_supplier` MySQL 8.4 database.

## Capabilities
- Supplier master profiles (`suppliers`) with optimistic locking (`@Version`), unique `supplier_code`, optional unique `registration_identifier`, lifecycle statuses (`UNDER_REVIEW`, `ACTIVE`, `SUSPENDED`, `INACTIVE`), and procurement eligibility enforcement.
- Multiple addresses (`supplier_addresses`) with at most one primary address per `(supplier_id, address_type)`.
- Multiple contacts (`supplier_contacts`) with at most one primary contact per supplier.
- Supplier-product mappings (`supplier_products`) referencing external `ProductService` IDs (no cross-service DB joins), optional REST validation via `ProductReferenceClient`, and at most one preferred supplier per product.
- **Transactional Outbox** (`outbox_events`) publishing versioned events (`SupplierCreated`, `SupplierUpdated`, `SupplierActivated`, `SupplierSuspended`, `SupplierDeactivated`, `SupplierProductLinked`, `SupplierProductUpdated`) to `stockflow.supplier.events.v1`.

## Security
- Independent stateless JWT validation (never trusts client-supplied `X-User-*` headers).
- Method-level authorization: `ROLE_ADMIN`, `SUPPLIERS_VIEW`, `SUPPLIERS_CREATE`, `SUPPLIERS_UPDATE`, `SUPPLIERS_DELETE`, `SUPPLIERS_MANAGE_STATUS`, `SUPPLIERS_MANAGE_CONTACTS`, `SUPPLIERS_MANAGE_PRODUCTS`.
