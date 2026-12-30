# M6 Security Review

- **DLQ replay authorization**: `/api/v1/notifications/dlq/**` enforces `@PreAuthorize("hasRole('ADMIN')")`. Verified in `DlqReplaySecurityTest` that `VIEWER` receives `403 Forbidden` on both list and replay endpoints.
- **Notification privacy**: All personal notification APIs remain strictly scoped to JWT `sub`.
- **Self-approval guard**: Verified `buyer-1` cannot approve their own PO (`403 SELF_APPROVAL_FORBIDDEN`).
- **Batch replay cap**: `DlqService.replayBatch` rejects batches larger than 25 items to prevent accidental replay storms.
- **No hardcoded secrets**: All credentials and JWT keys are injected via environment variables.
