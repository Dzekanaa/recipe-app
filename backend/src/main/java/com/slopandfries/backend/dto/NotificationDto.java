package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.Notification;
import com.slopandfries.backend.model.NotificationType;
import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        NotificationType type,
        String message,
        LocalDateTime createdAt,
        boolean read,
        Long targetId) {

    public static NotificationDto from(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getMessage(), n.getCreatedAt(), n.isRead(),
                n.getTargetId());
    }
}
