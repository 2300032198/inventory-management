# StockFlow M8.1 JWT Migration Plan (HS256 → RS256)

## Dependency Graph
```mermaid
flowchart LR
  K1["1. Externalize persistent RSA keypair (PKCS#8) + kid"] --> K2["2. Sign with RS256 + add aud claim"]
  K2 --> K3["3. Dual-verify (JWKS RS256 + HS256 fallback flag)"]
  K3 --> K4["4. Live verification across all 8 verifiers"]
  K4 --> K5["5. Disable HS256 fallback & retire shared JWT_SECRET"]
```

## Key Requirements
1. **Key Persistence:** Load RSA-2048 private/public keys from mounted read-only files (`JWT_RSA_PRIVATE_KEY_PATH`, `JWT_RSA_PUBLIC_KEY_PATH`) or secret manager — never generate ephemeral keys in production.
2. **JWKS Rotation:** Publish active + previous `kid` in `/.well-known/jwks.json` during rotation window (`≥ 2× accessTokenTtlSeconds`).
3. **Strict Claims Verification:** Enforce `iss=stockflow-auth`, `aud=stockflow-api`, `exp`, `nbf`, and `kid` lookup.
4. **Service Identity Isolation:** Issue service tokens with `typ=SERVICE` and `aud=stockflow-internal`; block `SERVICE` tokens from user-facing endpoints (`@PreAuthorize` rejects `ROLE_SERVICE` on user-scoped APIs).
5. **Rollback:** Flip `JWT_ALLOW_HS256_FALLBACK=true` if any verifier fails JWKS refresh.
