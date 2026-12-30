# Requirements — StockFlow (M1)

## Functional Requirements (M1)

### FR-1: Identity & Authentication
- `FR-1.1`: Users authenticate via email and password through the API Gateway (`POST /api/v1/auth/login`).
- `FR-1.2`: Passwords are hashed using BCrypt (cost factor 12 in production profile).
- `FR-1.3`: Successful login returns a short-lived signed JWT access token (JSON body) and sets an `HttpOnly`, `SameSite=Lax` (configurable `Secure`) refresh token cookie.
- `FR-1.4`: Raw refresh tokens are never persisted; only SHA-256 hashes are stored in `refresh_tokens`.
- `FR-1.5`: Refresh endpoint (`POST /api/v1/auth/refresh`) rotates the refresh token and revokes the previous token. Reusing a revoked token revokes the entire token family for that user.
- `FR-1.6`: Logout (`POST /api/v1/auth/logout`) revokes the active refresh token and clears the cookie.
- `FR-1.7`: `GET /api/v1/auth/me` returns the authenticated user's profile, roles, and permissions derived strictly from the validated security context.
- `FR-1.8`: Disabled or locked accounts cannot authenticate or refresh tokens.
- `FR-1.9`: Public unrestricted administrator registration is **prohibited**. Initial administrator provisioning is performed securely via environment-provided credentials at startup when no admin exists.
- `FR-1.10`: Authentication events (login success/failure, logout, refresh reuse, account disabled) are recorded in `auth_audit_logs`.

### FR-2: Authorization Foundation
- `FR-2.1`: Relational RBAC + permission schema: `users`, `roles`, `permissions`, `user_roles`, `role_permissions`.
- `FR-2.2`: Role-based and permission-based checks via Spring Security `@PreAuthorize` / method security.
- `FR-2.3`: Future tenant-level authorization (`tenantId` claim and row-level scoping) documented without polluting M1 with fake tenancy logic.

### FR-3: Service Discovery & API Gateway
- `FR-3.1`: Eureka discovery server registers `api-gateway` and `auth-service` with health checks enabled.
- `FR-3.2`: Spring Cloud Gateway routes `/api/v1/auth/**` to `lb://AUTH-SERVICE`.
- `FR-3.3`: Gateway validates JWT access tokens on all protected routes and strips/overwrites untrusted client-supplied identity headers (`X-User-Id`, `X-User-Roles`, `X-User-Email`).
- `FR-3.4`: Gateway attaches an `X-Correlation-Id` header to every request and propagates it in responses.
- `FR-3.5`: Gateway enforces Redis-backed or in-memory fallback rate limiting and returns consistent RFC-7807 / structured JSON error payloads.

### FR-4: Frontend Foundation
- `FR-4.1`: Enterprise SaaS login page connected directly to `POST /api/v1/auth/login` through the API Gateway (zero mock authentication).
- `FR-4.2`: In-memory access token storage with silent refresh via `HttpOnly` cookie on page reload.
- `FR-4.3`: Protected route guard redirecting unauthenticated users to `/login` and unauthorized users to `/unauthorized`.
- `FR-4.4`: Responsive application shell with sidebar navigation (clearly marking planned modules as upcoming/disabled), top navigation bar, and user profile menu with logout.
- `FR-4.5`: Initial dashboard displaying authenticated user details, assigned roles/permissions, milestone status, and clearly labeled placeholder cards for future domain analytics.

## Non-Functional Requirements
- **Security**: Stateless JWT validation, BCrypt hashing, zero secret logging, CORS allow-list, security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Cache-Control`).
- **Reliability**: Docker health checks, startup dependency ordering, Flyway versioned migrations, graceful error handling.
- **Maintainability**: Maven parent POM, consistent package naming (`com.stockflow.<service>`), modular clean layering (`config`, `controller`, `service`, `domain`, `repository`, `security`, `exception`, `dto`).
- **Testability**: Unit + realistic Spring Boot integration tests, Testcontainers-ready profiles, Vitest + React Testing Library UI tests, Playwright E2E readiness.
