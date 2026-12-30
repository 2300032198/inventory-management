package com.stockflow.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "stockflow.gateway")
public record GatewayProperties(
        Jwt jwt,
        List<String> publicPaths
) {
    public record Jwt(
            String secret,
            String issuer
    ) {
    }
}
