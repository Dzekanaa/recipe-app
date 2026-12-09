package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// The patterns must stay in sync with the validators in the frontend register page
// (shared/validators: username-format, email-format, password-criteria).
public record RegisterRequest(
        @NotBlank(message = "Username is required.")
        @Pattern(regexp = "^[A-Za-z0-9_.-]{3,30}$",
                message = "Username must have 3-30 characters: letters, digits, dot, underscore or hyphen.")
        String username,

        @NotBlank(message = "Email is required.")
        @Size(max = 254, message = "Enter a valid email address.")
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$", message = "Enter a valid email address.")
        String email,

        @NotBlank(message = "Password is required.")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[\\x20-\\x7E]{8,72}$",
                message = "Use 8-72 characters with an uppercase letter, a lowercase letter and a digit.")
        String password) {
}
