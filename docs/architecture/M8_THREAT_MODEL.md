# StockFlow M8 Threat Model (STRIDE)

| STRIDE Category | Target Component | Threat Scenario | Existing Mitigation | M8 Planned Hardening |
|---|---|---|---|---|
| **Spoofing** | JWT / Inter-service | Compromised domain service mints `ROLE_ADMIN` token using shared `JWT_SECRET` | Base64 256-bit HMAC, issuer check | Asymmetric RS256/EdDSA + JWKS (`SEC-03`) |
| **Spoofing** | Kafka KRaft | Rogue container publishes fake `PurchaseOrderApproved` event | Single local bridge network | SASL_SSL + ACLs (`SEC-01`) |
| **Tampering** | Inventory & PO DB | Unencrypted JDBC traffic or excessive DB grants | Least-privilege per-service DB users, CHECK constraints | TLS (`sslMode=VERIFY_IDENTITY`) in prod profile (`SEC-02`) |
| **Repudiation** | Approvals & DLQ | User denies approving PO or replaying DLQ event | Immutable `purchase_order_status_history`, `auth_audit_logs`, `notification_dlq_replay_history` | Add `traceId` to audit records & preserve immutable retention |
| **Information Disclosure** | Logs, Traces, Errors | Tokens/passwords leak into Loki/Tempo or raw stack traces returned | `GlobalExceptionHandler` masks stack traces; JSON log check passed | Automated secret-redaction filter tests & OTel header exclusion |
| **Denial of Service** | Gateway / Login / DLQ | Brute-force login or replay storm | Redis rate limiter, login throttling, DLQ batch cap (25) | Add per-user API quotas & Compose CPU/mem limits |
| **Elevation of Privilege** | Container / Network | Compromised Promtail or Gateway pivots to MySQL | Non-root `USER stockflow`, `127.0.0.1` bindings | Network segmentation (`SEC-09`), `cap_drop: [ALL]` (`SEC-07`), socket proxy (`SEC-06`) |
