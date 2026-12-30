# StockFlow M8.1 Security Gap Audit (Read-Only)
**Date:** 2026-12-29  
**Baseline:** M8 Core Complete (`18` containers, `47/47` backend tests, `16/16` frontend tests)

## Verified Current State vs. Remaining Gaps
| Gap Area | Verified Current Implementation | Production Gap | Risk |
|---|---|---|---|
| **JWT Signing (`WP-1`)** | `JwtTokenProvider.java` signs with `HS256`; `JwksController.java` serves an **ephemeral** RSA-2048 public key generated at startup | Restarting `auth-service` regenerates the RSA keypair; domain services still verify `HS256` only | **High** (before RS256 cutover) |
| **Service Tokens (`WP-1`)** | `ServiceTokenIssuer.java` mints 60s `HS256` tokens with `roles=["SERVICE"]` | Uses shared `JWT_SECRET`; no separate `aud` claim or asymmetric signing | **Medium** |
| **Network Isolation (`WP-2`)** | Single flat Docker bridge `stockflow-network` | `api-gateway` and monitoring containers have direct L3/TCP reachability to `mysql:3306` and `kafka:9092` | **Medium** |
| **Promtail Socket (`WP-3`)** | `/var/run/docker.sock:/var/run/docker.sock:ro` mounted into `stockflow-promtail` | Read-only Docker socket still exposes container inspect/metadata API | **Medium** |
| **MySQL & Kafka TLS (`WP-4`)** | Documented in `infrastructure/security/prod-tls-reference.env.example`; dev uses `useSSL=false` & `PLAINTEXT://:9092` | Not yet wired into automated `prod` Compose overlay with test PKI | **High** (in non-local env) |
