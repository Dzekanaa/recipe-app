package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LookupRequest(
        @NotBlank(message = "Name is required.")
        @Size(max = 100, message = "Name can have at most 100 characters.")
        String name) {
}
