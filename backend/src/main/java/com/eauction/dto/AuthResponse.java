package com.eauction.dto;

import java.util.Set;

public record AuthResponse(
        String token,
        String tokenType,
        Long userId,
        String username,
        Set<String> roles) {
}
