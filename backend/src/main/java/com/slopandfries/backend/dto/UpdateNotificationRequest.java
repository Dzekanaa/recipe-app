package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotNull;

// Body of PATCH /api/users/me/notifications/{id}
public record UpdateNotificationRequest(@NotNull(message = "\"read\" is required.") Boolean read) {
}
