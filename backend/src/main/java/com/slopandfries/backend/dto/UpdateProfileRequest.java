package com.slopandfries.backend.dto;

import jakarta.validation.constraints.Size;

// The username is intentionally not here: it cannot be changed.
// regionCode: a code from GET /api/regions, or null/empty to clear the region.
public record UpdateProfileRequest(
        @Size(max = 1000, message = "Biography can have at most 1000 characters.") String bio,
        String regionCode) {
}
