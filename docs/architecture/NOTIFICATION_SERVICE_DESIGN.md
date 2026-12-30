# NotificationService Design (M5)

- **Port:** `8087`
- **Database:** `stockflow_notification` (MySQL 8.4, Flyway `V1__init_notification_schema.sql`)
- **API Prefix:** `/api/v1/notifications/**`
- **Subscribed Kafka Topics:**
  - `stockflow.procurement.events.v1`
  - `stockflow.inventory.events.v1`

## Schema
1. `notification_templates` (seeded with 9 default IN_APP templates)
2. `notifications` (recipient-scoped alerts with read status)
3. `notification_preferences` (per-user, per-event-type channel toggles)
4. `notification_delivery_attempts` (audit trail of delivery outcomes)
5. `notification_consumer_inbox` (primary-key `event_id` deduplication)

## Security
- Validates JWT access tokens independently using Base64-decoded `JWT_SECRET` and `perms` claims (matching M1–M4).
- All read/mark-read/preference endpoints are strictly scoped to the authenticated JWT `sub`; users cannot view or mutate another user's notifications.
