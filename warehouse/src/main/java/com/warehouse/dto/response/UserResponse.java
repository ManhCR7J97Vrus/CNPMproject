package com.warehouse.dto.response;

import com.warehouse.entity.enums.Role;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        String phone,
        String addr,
        Role role,
        boolean active) {
}
