package com.warehouse.dto.response;

import com.warehouse.entity.enums.Role;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        String username,
        String fullName,
        Role role) {
}
