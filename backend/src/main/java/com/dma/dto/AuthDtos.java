
package com.dma.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

/** Request/response shapes for the auth API. */
public class AuthDtos {

    public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 64, message = "Password must be 8-64 characters")
        String password
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email")
        String email,

        @NotBlank(message = "Password is required")
        String password
    ) {}

    public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
        String fullName
    ) {}

    public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 64, message = "New password must be 8-64 characters")
        String newPassword
    ) {}

    public record UserDto(
        Long id,
        String fullName,
        String email,
        LocalDateTime createdAt
    ) {}

    public record AuthResponse(String token, UserDto user) {}
}
