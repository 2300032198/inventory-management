# StockFlow M8.1 Acceptance Criteria & Negative Test Matrix

1. **RS256 Persistence & Cutover:** Restarting `auth-service` preserves the active `kid` in `/.well-known/jwks.json`; previously issued RS256 tokens stay valid.
2. **Invalid JWT Negative Tests:** Tokens with bad signatures, expired `exp`, wrong `iss`, wrong `aud`, or unknown `kid` are rejected with `401`.
3. **HS256 Retirement:** With `JWT_ALLOW_HS256_FALLBACK=false`, forged HS256 tokens are rejected by Gateway and all 7 domain services.
4. **Service Token Isolation:** `SERVICE` tokens cannot access `/api/v1/notifications/**` or PO approval endpoints (`403`).
5. **Network Isolation:** `api-gateway` cannot open TCP connections to `mysql:3306`; `prometheus` cannot reach `mysql:3306`.
6. **Socket-Free Promtail:** `stockflow-promtail` has no direct `/var/run/docker.sock` mount and still delivers structured JSON logs to Loki with `traceId` correlation.
7. **Production TLS & Kafka ACLs:** Unencrypted MySQL connection and wrong-topic Kafka produce fail in `prod` overlay test.
8. **Actuator Isolation:** `GET http://127.0.0.1:18080/actuator/prometheus` returns `401`/`404` (never exposed through Gateway).
9. **Regression:** All 9 Maven modules (incl. MySQL 8.4 Testcontainers) and frontend `typecheck`/`lint`/`test`/`build` pass.
