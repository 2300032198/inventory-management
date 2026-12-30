# Security Design — StockFlow

## Defense-in-Depth Model
1. **API Gateway**: Terminates public requests, assigns `X-Correlation-Id`, enforces CORS allow-list, applies rate limiting, validates JWT signatures/expiry on protected routes, and strips untrusted `X-User-*` headers before forwarding.
2. **AuthService & Future Resource Services**: Operate as stateless Spring Security resource services validating the JWT directly. Direct calls to internal ports cannot bypass authentication.

## Password & Credential Security
- Passwords hashed with **BCrypt** (configurable strength; default `12`, `4` allowed strictly in test profile for fast test execution).
- **Administrator Bootstrap**: No hardcoded passwords and no public admin signup endpoint. On startup, if no `ROLE_ADMIN` user exists and `INITIAL_ADMIN_EMAIL` + `INITIAL_ADMIN_PASSWORD` are supplied, AuthService provisions the initial admin account and logs the event without logging any secret.
- Passwords, access tokens, refresh tokens, and signing secrets are **never logged**.

## Token Lifecycle
| Token | Format | Lifetime | Storage | Revocation |
|---|---|---|---|---|
| Access Token | Signed JWT (`HS256` / HMAC-SHA256) | 15 minutes (`900s`) | React memory only | Short TTL + immediate rejection on signature/expiry failure |
| Refresh Token | Cryptographically random opaque 256-bit token (Base64URL) | 7 days (`604800s`) | Browser `HttpOnly`, `SameSite=Lax`, `Secure` (prod) cookie; **SHA-256 hash** in MySQL | Rotated on every refresh; reuse of revoked token revokes entire family |

### JWT Claims
```json
{
  "sub": "<user-uuid>",
  "iss": "stockflow-auth",
  "email": "admin@stockflow.local",
  "roles": ["ROLE_ADMIN"],
  "perms": ["USERS_READ", "USERS_WRITE", "DASHBOARD_READ"],
  "iat": 1735360000,
  "exp": 1735360900,
  "jti": "<unique-token-id>"
}
```
Sensitive fields (password hash, phone, internal DB IDs, refresh tokens) are **never** included in JWT claims.

## Security Headers
Both API Gateway and AuthService emit:
- `X-Content-Type-Options: nosniff`
- `X-Frame-Options: DENY`
- `Referrer-Policy: strict-origin-when-cross-origin`
- `Cache-Control: no-store` (for auth responses)
- `Strict-Transport-Security` (enabled when HTTPS is active in production)

## Login Rate Limiting
- AuthService enforces per-key (`email` + client IP) login attempt throttling using a bounded sliding/fixed window counter (configurable max attempts & window). Excess attempts return `429 Too Many Requests`.
- API Gateway configures Redis-backed `RequestRateLimiter` in production/Docker profiles.

## CSRF Strategy
- Access tokens travel via `Authorization: Bearer <token>` (immune to CSRF).
- Refresh token cookie uses `HttpOnly`, `SameSite=Lax`, and path restricted to `/api/v1/auth`.
- In production cross-site deployments, pair `SameSite=None; Secure` with a double-submit CSRF token header (`X-XSRF-TOKEN`).

## Future Tenant-Level Authorization
When multi-tenancy is introduced in a future milestone:
- Add `tenant_id` (UUID) column to user and domain tables.
- Embed `tid` claim in signed JWT emitted exclusively by AuthService.
- Validate `tid` inside each resource service via a shared `TenantContext`; never trust client-supplied `X-Tenant-Id` headers.
- Enforce Hibernate/JPA filtering or explicit repository predicates scoped by `tenantId`.
