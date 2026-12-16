package com.warehouse.dto.request;

import com.warehouse.entity.enums.Role;
import jakarta.validation.constraints.*;

public final class UserRequest {
    private UserRequest() {}

    public record Create(@NotBlank @Size(max = 50) String username,
                         @NotBlank @Size(max = 72) String password,
                         @NotBlank @Size(max = 100) String fullName,
                         @Email @Size(max = 100) String email,
                         @Size(max = 20) String phone,
                         @Size(max = 255) String addr,
                         @NotNull Role role) {}

    public record Update(@NotBlank @Size(max = 100) String fullName,
                         @Email @Size(max = 100) String email,
                         @Size(max = 20) String phone,
                         @Size(max = 255) String addr,
                         @NotNull Role role, boolean active) {}

    public record Profile(@NotBlank @Size(max = 100) String fullName,
                          @Email @Size(max = 100) String email,
                          @Size(max = 20) String phone,
                          @Size(max = 255) String addr) {}
}
