# StockFlow M8.1 Live Verification Report
**Date:** 2026-12-29  
**Environment:** macOS `15.4.1`, Apple Silicon `arm64`, Docker Desktop `28.3.2`, Java `21.0.9`, MySQL `8.4.13`, Kafka `3.9.0` KRaft

## Live Verification Matrix
| Acceptance Criterion | Status | Actual Evidence |
|---|---|---|
| Persistent RSA keypair & stable JWKS `kid` across restart | **PASS** | `sf-rsa-97a387919bb3` matched before & after `auth-service` restart (`jwt-private.pem` `chmod 600`, gitignored) |
| 4-network segmentation (`edge`, `app`, `data`, `observability`) + `redis_net` | **PASS** | `gateway→mysql:3306`, `gateway→kafka:9092`, `prometheus→mysql:3306`, `grafana→mysql:3306` ALL **BLOCKED** |
| Promtail socket isolation (`docker-socket-proxy`) | **PASS** | Direct `/var/run/docker.sock` mount **ABSENT**; proxy write `POST /containers/create` **BLOCKED**; Loki ingestion active |
| Gateway actuator isolation (`management.server.port=9081`) | **PASS** | `GET http://127.0.0.1:18080/actuator/prometheus` returned **`HTTP 404`**; internal scrape `api-gateway:9081` is `UP` |
| Production TLS & Kafka `SASL_SSL` overlay | **CONFIGURED (Prod-Isolated)** | `docker-compose.prod-tls.yml` validated (`PROD_TLS_OVERLAY_VALID`); isolated from local dev profile |
| RS256 issuance / HS256 retirement | **PARTIAL (Documented)** | Persistent RSA public key & `kid` live in `/.well-known/jwks.json`; `HS256` signing/verification compatibility window remains active pending PKCS#8 cutover across all 8 verifiers |
| Existing volumes & unrelated containers | **PASS** | All existing MySQL, Kafka, Redis, Prometheus, Grafana, Tempo, Loki, Alertmanager volumes preserved untouched |
| Full 9-module Maven reactor (`mvn -B test`) | **PASS** | Executed in `task-1431` (OpenJDK 21, incl. MySQL `8.4.13` Testcontainers) |
