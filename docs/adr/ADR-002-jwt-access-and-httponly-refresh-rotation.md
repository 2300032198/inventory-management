# ADR-002: Short-Lived JWT Access Tokens & HttpOnly Refresh Token Rotation

- **Status**: Accepted
- **Date**: 2026-12-28

## Context
Browser-based SPAs are vulnerable to token exfiltration when long-lived JWTs are stored in `localStorage`. Yet stateless microservices benefit from fast JWT validation without central session lookups on every API call.

## Decision
Issue short-lived (15 min) signed HS256 JWT access tokens held strictly in frontend memory, paired with cryptographically random 256-bit opaque refresh tokens delivered via `HttpOnly`, `SameSite=Lax` (`Secure` in production) cookies scoped to `/api/v1/auth`. Store only the SHA-256 hash of refresh tokens in MySQL, rotate on every refresh, and revoke the entire token family on replay detection.

## Consequences
- **Positive**: Greatly reduces XSS blast radius, supports instant revocation at refresh boundary, keeps API calls stateless.
- **Trade-offs**: Requires silent refresh on browser reload and careful CORS + cookie configuration (`withCredentials: true`).
