package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.NotificationDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.model.Notification;
import com.slopandfries.backend.model.NotificationType;
import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.NotificationRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Creating notifications (used by other services) and reading them (NotificationController).
@Service
@RequiredArgsConstructor
public class NotificationService {

    public static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notifications;
    private final UserRepository users;

    // ---------------------------------------------------------------- sending
    // called from other services, so it joins their transaction: if their change is rolled back,
    // the notification is not saved either

    @Transactional
    public void send(User recipient, NotificationType type, String message, Long targetId) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(type);
        n.setMessage(message);
        n.setTargetId(targetId);
        notifications.save(n);
    }

    // to every administrator, except `except` (an admin does not need a notification about their own action)
    @Transactional
    public void sendToAdmins(NotificationType type, String message, Long targetId, User except) {
        for (User admin : users.findByRole(Role.ADMIN)) {
            if (except != null && Objects.equals(admin.getId(), except.getId())) continue;
            send(admin, type, message, targetId);
        }
    }

    // ---------------------------------------------------------------- reading

    @Transactional(readOnly = true)
    public PageResponse<NotificationDto> list(String username, int page, int size) {
        User user = currentUser(username);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageResponse.from(notifications.findByRecipientId(user.getId(), pageable).map(NotificationDto::from));
    }

    @Transactional(readOnly = true)
    public long unreadCount(String username) {
        return notifications.countByRecipientIdAndReadFalse(currentUser(username).getId());
    }

    @Transactional
    public NotificationDto setRead(String username, Long id, boolean read) {
        Notification n = notifications.findByIdAndRecipientId(id, currentUser(username).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "This notification does not exist."));
        n.setRead(read);
        return NotificationDto.from(n);
    }

    @Transactional
    public void markAllRead(String username) {
        notifications.markAllRead(currentUser(username).getId());
    }

    private User currentUser(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Your account no longer exists. Please sign in again."));
    }
}
