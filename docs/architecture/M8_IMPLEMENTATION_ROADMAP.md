# StockFlow M8 Implementation Roadmap

## Dependency Graph
```mermaid
flowchart LR
  P1["Phase 1: Service-to-Service Auth Fix (SEC-04)"] --> P2["Phase 2: Asymmetric JWT / JWKS (SEC-03)"]
  P3["Phase 3: Header, CSRF & Redaction Parity (SEC-05, SEC-10)"] --> P6["Phase 6: Automated Security Regression & SCA (SEC-08)"]
  P4["Phase 4: Network Segmentation & Container Hardening (SEC-06, SEC-07, SEC-09)"] --> P6
  P5["Phase 5: Prod TLS Profiles for MySQL & Kafka (SEC-01, SEC-02)"] --> P6
  P2 --> P6
```

## Phased Plan (~5–6 Engineering Days)
1. **Phase 1 — Service-to-Service Identity (`SEC-04`, 1d):** Introduce scoped service token (or client-credentials flow) for `InventoryReceiptRetryScheduler` so background GRN retries authenticate cleanly against `inventory-service`.
2. **Phase 2 — Asymmetric JWT / JWKS (`SEC-03`, 1.5d):** Switch `auth-service` to RS256/EdDSA signing with public JWKS endpoint; update Gateway + 7 services to verify using public key only (no shared signing secret).
3. **Phase 3 — Security Header & CSRF Parity (`SEC-05`, `SEC-10`, 0.5d):** Align `notification-service` security headers and enforce strict `Origin` check on cookie-based `/refresh` and `/logout`.
4. **Phase 4 — Docker Network & Container Hardening (`SEC-06`, `SEC-07`, `SEC-09`, 1d):** Split `stockflow-network` into `edge`, `app`, `data`, `observability`; add `no-new-privileges`, `cap_drop: [ALL]`, and replace direct Docker socket mount on `promtail` with read-only allowlisted proxy or container log mount.
5. **Phase 5 — Production TLS Profiles (`SEC-01`, `SEC-02`, 1d):** Add `prod` TLS profiles for MySQL (`sslMode=VERIFY_IDENTITY`) and Kafka (`SASL_SSL` + ACLs) using locally generated dev test certs (zero paid CA).
6. **Phase 6 — SCA & Automated Negative Auth Tests (`SEC-08`, 0.5–1d):** Add Trivy image scan, `npm audit`, OWASP Dependency-Check, and automated cross-service negative auth/IDOR/CSRF tests.

## Rollback Strategy
- Keep `HS256` fallback flag during Phase 2 migration window until all 8 verifiers switch to JWKS.
- TLS profiles are scoped strictly to `application-prod.yml` so local Compose stays instantly revertible.
- Never alter existing Flyway migrations or delete DB/Kafka/observability volumes.
