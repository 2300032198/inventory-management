# Contributing to StockFlow

Thank you for contributing to StockFlow.

## Development Workflow

1. Create a focused feature or fix branch from `main`.
2. Preserve microservice database ownership — never query another service's database directly.
3. Never edit an already-applied Flyway migration; always add a new versioned migration (`V<N>__description.sql`).
4. Keep changes covered by automated tests:
   - Backend (Java 21): `mvn -B -f backend/pom.xml test`
   - Frontend: `cd frontend && npm run typecheck && npm run lint && npm run test -- --run && npm run build`
5. Never commit `.env` files, private keys (`*.pem`, `*.key`), certificates, tokens, or raw performance logs containing credentials.
6. Keep Docker Compose changes validated with `docker compose config --quiet`.

## Code Conventions

- Follow `.editorconfig` formatting rules (UTF-8, LF line endings, 2 spaces for web/YAML/JSON, 4 spaces for Java).
- Use `BigDecimal` (`DECIMAL(19,4)`) for all inventory quantities and monetary values; never use floating-point arithmetic.
- Emit business events through the transactional outbox rather than direct fire-and-forget Kafka sends inside DB transactions.
- Update relevant documentation under `docs/` when changing APIs, schemas, or architecture.
