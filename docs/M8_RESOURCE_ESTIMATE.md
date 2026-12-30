# StockFlow M8 Resource Estimate

- **Additional Runtime Memory:** `~20–50 MiB` (optional lightweight `docker-socket-proxy` sidecar only). All other M8 hardening (RS256/JWKS, security headers, network segmentation, `cap_drop`, prod TLS profiles) adds **negligible** RAM overhead.
- **Additional Persistent Volumes:** `0` required (local TLS test certs mounted read-only if enabled).
- **Engineering Effort:** `~5–6 days` across 6 sequential phases.
- **Cost:** `\$0` (100% open-source tools: Spring Security, Trivy, OWASP Dependency-Check, OpenSSL self-signed test CA).
