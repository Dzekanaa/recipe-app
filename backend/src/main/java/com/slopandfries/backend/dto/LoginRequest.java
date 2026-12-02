package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;

// "username" accepts either the username or the e-mail address
public record LoginRequest(
        @NotBlank(message = "Username is required.") String username,
        @NotBlank(message = "Password is required.") String password) {
}
