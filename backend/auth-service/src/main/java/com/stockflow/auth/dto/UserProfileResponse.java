package com.stockflow.auth.dto;

import java.time.Instant;
import java.util.List;

public record UserProfileResponse(
        String id,
        String email,
        String firstName,
        String lastName,
        String status,
        List<String> roles,
        List<String> permissions,
        Instant createdAt
) {
}
