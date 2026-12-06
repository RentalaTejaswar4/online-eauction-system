package com.eauction.dto;

import java.time.Instant;
import java.util.Set;

public record UserResponse(
        Long id,
        String username,
        String email,
        String firstName,
        String lastName,
        boolean active,
        boolean emailVerified,
        Set<String> roles,
        Instant createdAt) {
}
