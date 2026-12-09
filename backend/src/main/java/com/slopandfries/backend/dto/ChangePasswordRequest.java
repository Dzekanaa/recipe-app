package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body of PUT /api/users/me/password.
// max 72: BCrypt only looks at the first 72 bytes of a password.
public record ChangePasswordRequest(
        @NotBlank(message = "Enter your current password.") String currentPassword,
        @NotBlank(message = "Enter a new password.")
        @Size(min = 8, max = 72, message = "The new password must have between 8 and 72 characters.")
        String newPassword) {
}
