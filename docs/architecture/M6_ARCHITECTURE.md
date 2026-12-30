# StockFlow M6 Architecture

M6 hardens the M1–M5 microservices platform with:
1. **DLQ persistence & safe admin replay** in `notification-service` (`V2__add_dlq_events.sql`: `notification_dlq_events`, `notification_dlq_replay_history`).
2. **Server-aggregated procurement analytics** in `purchase-order-service` (`GET /api/v1/procurement/analytics`).
3. **MySQL 8.4 Testcontainers integration suites** (`PurchaseOrderMySql84IntegrationTest`, `NotificationMySql84IntegrationTest`) using `@Testcontainers(disabledWithoutDocker = true)`.
4. **Prometheus + Grafana observability stack** under `infrastructure/monitoring/`.
5. **Enterprise React UX**: `PurchaseOrderDetailPage`, `ApprovalInboxPage`, `GrnDetailPage`, `NotificationBellDropdown`, `NotificationPreferencesPage`, and analytics-backed `ProcurementDashboardPage`.
