# StockFlow M8.1 Production TLS & Kafka SASL_SSL Plan

## 1. MySQL 8.4 TLS (`prod` Overlay Only)
- Enable `require_secure_transport = ON` in production MySQL config with CA-signed server cert.
- Configure JDBC URLs in `application-prod.yml`: `sslMode=VERIFY_IDENTITY` with CA truststore and hostname verification.
- Keep `useSSL=false` strictly inside local `dev` profile.

## 2. Kafka 3.9 KRaft `SASL_SSL` & ACLs
- Switch production listener from `PLAINTEXT://:9092` to `SASL_SSL://:9092` with `SCRAM-SHA-256`.
- Enforce least-privilege topic ACLs matching `infrastructure/security/prod-tls-reference.env.example` (each domain service writes only its own topic; `notification-service` reads `procurement` + `inventory` only).

## 3. Secrets & Certificate Rotation
- Provision truststores/keystores via read-only Docker secrets / Vault / cloud KMS — never commit `.p12`, `.jks`, or `.pem` private keys.
- Rotate certificates at least 30 days prior to expiration with rolling restarts.
