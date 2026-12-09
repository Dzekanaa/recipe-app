package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.NotificationDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.dto.UnreadCountResponse;
import com.slopandfries.backend.dto.UpdateNotificationRequest;
import com.slopandfries.backend.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

// Own notifications (signed in, protected by the /api/users/me/** rule in SecurityConfig):
//   GET   /api/users/me/notifications?page=0&size=20   newest first
//   GET   /api/users/me/notifications/unread-count     { "count": 3 }
//   PATCH /api/users/me/notifications/{id}             { "read": true | false }
//   POST  /api/users/me/notifications/read-all         204
@RestController
@RequestMapping("/api/users/me/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notifications;

    @GetMapping
    public PageResponse<NotificationDto> list(Authentication auth,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return notifications.list(auth.getName(), page, size);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(Authentication auth) {
        return new UnreadCountResponse(notifications.unreadCount(auth.getName()));
    }

    @PatchMapping("/{id}")
    public NotificationDto setRead(Authentication auth, @PathVariable Long id,
                                   @Valid @RequestBody UpdateNotificationRequest request) {
        return notifications.setRead(auth.getName(), id, request.read());
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(Authentication auth) {
        notifications.markAllRead(auth.getName());
    }
}
