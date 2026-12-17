package com.salonease.notification.controller;

import com.salonease.common.ApiResponse;
import com.salonease.notification.entity.EmailNotification;
import com.salonease.notification.entity.NotificationStatus;
import com.salonease.notification.repository.EmailNotificationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin/notifications")
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationController {

    private final EmailNotificationRepository notificationRepository;

    public AdminNotificationController(EmailNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public record NotificationLogDto(
            Long id,
            String recipientEmail,
            String subject,
            String templateName,
            Long relatedBookingId,
            NotificationStatus status,
            int attemptCount,
            String lastError,
            Instant createdAt,
            Instant sentAt
    ) {
        static NotificationLogDto from(EmailNotification n) {
            return new NotificationLogDto(
                    n.getId(), n.getRecipientEmail(), n.getSubject(), n.getTemplateName(),
                    n.getRelatedBookingId(), n.getStatus(), n.getAttemptCount(),
                    n.getLastError(), n.getCreatedAt(), n.getSentAt());
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationLogDto>>> listNotifications() {
        List<NotificationLogDto> list = notificationRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .limit(100)
                .map(NotificationLogDto::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }
}
