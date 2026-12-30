# DLQ Replay Guide (`notification-service`)

## Endpoints (ADMIN Role Required)
- `GET /api/v1/notifications/dlq?status=DEAD_LETTERED&page=0&size=20` — list dead-lettered events and failure reasons.
- `GET /api/v1/notifications/dlq/{id}/history` — inspect replay audit history (`replayed_by`, `outcome`, `error_message`, `replayed_at`).
- `POST /api/v1/notifications/dlq/{id}/replay` — replay one event safely.
- `POST /api/v1/notifications/dlq/replay-batch` — replay up to **25** selected event IDs (`{ "ids": ["..."] }`).

## Safety Guarantees
- Preserves original `eventId`.
- Checks `notification_consumer_inbox` before creating notifications so duplicate replays return `SKIPPED_DUPLICATE`.
- Rejects non-admin callers with `403 Forbidden`.
- Never provides a blind "replay all" endpoint.
