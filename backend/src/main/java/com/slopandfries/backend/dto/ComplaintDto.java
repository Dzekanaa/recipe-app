package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.ComplaintReason;
import com.slopandfries.backend.model.ComplaintStatus;
import com.slopandfries.backend.model.ComplaintType;
import java.time.LocalDateTime;

// targetExists:    false if the reported content was deleted in the meantime
// statusChangedAt: when it was accepted, rejected or withdrawn, null while NEW
public record ComplaintDto(
        Long id,
        String reporterUsername,
        ComplaintType type,
        Long targetId,
        String targetTitle,
        boolean targetExists,
        ComplaintReason reason,
        String explanation,
        boolean imageReported,
        ComplaintStatus status,
        LocalDateTime createdAt,
        LocalDateTime statusChangedAt,
        String decisionReason) {
}
