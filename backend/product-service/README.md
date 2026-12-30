# product-service — Product & Category Management (M2)

Spring Boot `3.4.12` microservice (Java `21`, port `8082`) owning the `stockflow_product` MySQL 8.4 database.

## Capabilities
- Hierarchical categories with circular-parent prevention (`GET/POST/PUT/DELETE /api/v1/categories`, `GET /api/v1/categories/hierarchy`, `GET /api/v1/categories/{id}/products`).
- Product lifecycle CRUD with soft-delete, SKU/barcode uniqueness, search, filter, sort, and pagination (`GET/POST/PUT/DELETE /api/v1/products`, `/sku/{sku}`, `/barcode/{barcode}`).
- Image metadata persistence + `ProductImageStorage` abstraction (`LocalProductImageStorage` for dev; upload/retrieve via `POST /api/v1/products/{id}/image`, `GET /api/v1/products/images/{storageKey}`).
- **Transactional Outbox** (`outbox_events`) + scheduled Kafka publisher (`OutboxPublisherScheduler`) publishing versioned events (`ProductCreated`, `ProductUpdated`, `ProductDeactivated`, `CategoryCreated`, `CategoryUpdated`) to `stockflow.product.events.v1`.

## Security
- Stateless JWT validation directly inside the service (defense in depth; never trusts client `X-User-*` headers).
- Method-level RBAC/permission checks (`ROLE_ADMIN`, `PRODUCTS_READ`, `PRODUCTS_CREATE`, `PRODUCTS_UPDATE`, `PRODUCTS_DELETE`, `PRODUCTS_WRITE`, `CATEGORIES_MANAGE`).

## Migrations
- `V1__init_product_schema.sql`: `categories`, `products`, `outbox_events`.
