# NotificationService (M5)

Independent Spring Boot microservice owning user notification persistence, idempotent Kafka consumer inbox, delivery attempt logs, templates, and user preferences (`stockflow_notification`, port `8087`).

## Kafka Subscriptions
- `stockflow.procurement.events.v1`
- `stockflow.inventory.events.v1`

Deduplicates events by `eventId` in `notification_consumer_inbox`.

## API Prefix
- `/api/v1/notifications/**` (strictly scoped to the authenticated JWT `sub` — users can only read/update their own notifications and preferences).
