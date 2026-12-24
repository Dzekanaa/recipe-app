package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body of POST /api/admin/complaints/{id}/reject
public record RejectComplaintRequest(
        @NotBlank(message = "Enter why the report is rejected.")
        @Size(max = 1000, message = "The reason can have at most 1000 characters.") String reason) {
}
