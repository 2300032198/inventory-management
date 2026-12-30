package com.stockflow.notification.security;

import java.util.List;

public record StockFlowPrincipal(
        String userId,
        String email,
        List<String> roles,
        List<String> permissions
) {}
