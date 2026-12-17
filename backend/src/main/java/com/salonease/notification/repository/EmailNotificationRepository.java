package com.salonease.notification.repository;

import com.salonease.notification.entity.EmailNotification;
import com.salonease.notification.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface EmailNotificationRepository extends JpaRepository<EmailNotification, Long> {
    boolean existsByDedupKey(String dedupKey);

    List<EmailNotification> findTop50ByStatusAndNextRetryAtLessThanEqualOrderByCreatedAtAsc(
            NotificationStatus status, Instant now);
}
