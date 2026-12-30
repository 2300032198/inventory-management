package com.stockflow.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.auth")
public record AuthProperties(
        Jwt jwt,
        Cookie cookie,
        int bcryptStrength,
        RateLimit rateLimit,
        BootstrapAdmin bootstrapAdmin
) {
    public record Jwt(
            String secret,
            String issuer,
            long accessTokenTtlSeconds,
            long refreshTokenTtlSeconds
    ) {
    }

    public record Cookie(
            String name,
            String path,
            boolean secure,
            String sameSite
    ) {
    }

    public record RateLimit(
            int maxAttempts,
            long windowSeconds
    ) {
    }

    public record BootstrapAdmin(
            boolean enabled,
            String email,
            String password,
            String firstName,
            String lastName
    ) {
    }
}
