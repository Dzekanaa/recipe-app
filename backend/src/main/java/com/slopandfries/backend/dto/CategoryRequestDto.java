package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.RequestStatus;
import java.time.LocalDateTime;

// currentCategoryName:  the ingredient's category right now
// proposedCategoryName: the admin's alternative, only for ALTERNATIVE_PROPOSED
public record CategoryRequestDto(
        Long id,
        String authorUsername,
        Long ingredientId,
        String ingredientName,
        String currentCategoryName,
        String suggestedCategoryName,
        String explanation,
        RequestStatus status,
        LocalDateTime createdAt,
        LocalDateTime decidedAt,
        String proposedCategoryName) {
}
