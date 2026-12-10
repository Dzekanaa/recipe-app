package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record ActivateRequest(@NotBlank(message = "Activation token is required.") String token) {
}
