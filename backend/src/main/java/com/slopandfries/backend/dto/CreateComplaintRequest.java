package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.ComplaintReason;
import com.slopandfries.backend.model.ComplaintType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Body of POST /api/users/me/complaints
// imageReported: true = the image is inappropriate too; missing = false
public record CreateComplaintRequest(
        @NotNull(message = "Choose what you want to report.") ComplaintType type,
        @NotNull(message = "Choose what you want to report.") Long targetId,
        @NotNull(message = "Choose the reason for the report.") ComplaintReason reason,
        @Size(max = 1000, message = "The explanation can have at most 1000 characters.") String explanation,
        Boolean imageReported) {
}
