# StockFlow M7 Security Review (Audit Blueprint)

## Findings & Requirements
1. **Network Exposure:** Prometheus (`9090`), Grafana (`3001`), Tempo (`3200`), Loki (`3100`), and Alertmanager (`9093`) MUST bind to `127.0.0.1` only in local dev and sit behind VPN/mTLS/auth in any shared environment.
2. **Actuator Isolation:** API Gateway continues to route only `/api/v1/**` — `/actuator/prometheus` and `/actuator/health/**` remain internal to `stockflow-network`.
3. **Sensitive Data Redaction (Logs & Spans):**
   - Never log `Authorization` headers, cookies (`refresh_token`), passwords, `passwordHash`, `JWT_SECRET`, or raw DB credentials.
   - Ensure OpenTelemetry HTTP instrumentation excludes sensitive headers (`authorization`, `cookie`, `set-cookie`) from span attributes.
4. **Alertmanager Webhooks:** Keep Alertmanager configured with a safe local null/log receiver for M7 — do not embed external Slack/SMTP tokens in Git.
5. **Log Retention & PII:** Cap Loki local retention (`7d`) and Tempo block retention (`48h`–`72h`) to limit exposure of operational identifiers.
