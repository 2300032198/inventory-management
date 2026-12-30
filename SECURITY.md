# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in StockFlow, please **do not** open a public GitHub issue containing exploit details, credentials, or private data. Instead, report it privately to the repository maintainer (`2300032198`) via GitHub private vulnerability reporting or direct contact.

Include:
- Affected service or component
- Steps to reproduce or proof of concept
- Potential impact and suggested remediation (if known)

## Security Architecture Highlights

- **Zero Secrets in Source Control**: `.env`, `*.pem`, `*.key`, keystores, certificates, and `infrastructure/security/local-keys/` are excluded via `.gitignore`.
- **Asymmetric JWT Signing**: Persistent RSA-2048 JWKS (`auth-service`) with deterministic `kid`; short-lived `SERVICE` JWTs for internal scheduler calls.
- **Network Isolation**: Segmented Docker networks (`edge`, `app`, internal `data`, internal `redis_net`, `observability`, internal `socket_proxy_net`).
- **Least-Privilege Runtime**: `no-new-privileges:true`, `cap_drop: [ALL]`, internal-only Gateway actuator (`9081`), and read-only `docker-socket-proxy` for Promtail.
- **Production TLS**: Reference configuration is isolated in `docker-compose.prod-tls.yml` and `infrastructure/security/prod-tls-reference.env.example`.

## Known Security Transition Items

- Local development retains a backward-compatible `HS256` fallback pending full `RS256`/JWKS verifier cutover across all 8 services.
- Real CA-signed MySQL TLS and Kafka `SASL_SSL` certificates must be provisioned via a secrets manager before any production deployment.
