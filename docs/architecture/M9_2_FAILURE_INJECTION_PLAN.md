# StockFlow M9.2 — Failure Injection & Recovery Plan

## Safety Rules
- Never delete Docker volumes or execute `docker compose down -v`.
- Run chaos scenarios exclusively against disposable seeded test SKUs/POs.
- Record exact MTTR (time from fault removal to full green health + Eureka `UP` + Prometheus `9/9 UP`).

## Controlled Failure Matrix

| Scenario | Injection Method | Expected Behavior | Recovery Verification |
|---|---|---|---|
| **Kafka unavailable** | `docker stop stockflow-kafka` (60s) | Domain writes succeed via transactional outbox; pending rows queue safely with zero silent drops | `docker start stockflow-kafka` → outbox drains backlog to `0`, consumer inbox deduplicates |
| **Redis unavailable** | `docker stop stockflow-redis` (30s) | Documented fail-open or bounded 503 behavior on gateway rate limiter; health flags degraded | `docker start stockflow-redis` → rate limiting resumes automatically |
| **MySQL brief pause** | `docker pause stockflow-mysql` (10s) | HikariCP times out cleanly without hung threads or corrupted transactions | `docker unpause stockflow-mysql` → pools recover, zero stuck locks |
| **Consumer restart** | `docker restart stockflow-notification` mid-stream | Uncommitted offsets re-delivered; inbox table prevents duplicate notifications | Zero duplicates, lag returns to `0` |
| **Gateway restart** | `docker restart stockflow-gateway` under light load | Brief connection drop; readiness probe gates traffic | Auto-reconnects to Eureka DNS, `9/9` Prometheus UP |
| **Domain service restart** | `docker restart stockflow-inventory` | Graceful shutdown finishes in-flight requests; `purchase-order-service` retry scheduler holds pending receipts | Pending GRN receipts sync cleanly once `inventory-service` is `UP` |
| **Downstream latency** | Configured timeout test (e.g., 2s–5s synthetic delay) | Client timeouts trigger without exhausting Tomcat/Netty thread pools | Normal latency restored immediately when delay clears |
