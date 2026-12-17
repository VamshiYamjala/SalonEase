package com.salonease.notification.scheduler;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.notification.entity.EmailNotification;
import com.salonease.notification.entity.NotificationStatus;
import com.salonease.notification.repository.EmailNotificationRepository;
import com.salonease.notification.service.BookingNotificationService;
import com.salonease.notification.service.EmailService;
import com.salonease.payment.entity.PaymentAttempt;
import com.salonease.payment.entity.SalonPaymentSettings;
import com.salonease.payment.repository.PaymentAttemptRepository;
import com.salonease.payment.repository.SalonPaymentSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class PaymentAndNotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PaymentAndNotificationScheduler.class);

    private final PaymentAttemptRepository attemptRepository;
    private final SalonPaymentSettingsRepository paymentSettingsRepository;
    private final EmailNotificationRepository notificationRepository;
    private final BookingRepository bookingRepository;
    private final BookingNotificationService bookingNotificationService;
    private final EmailService emailService;

    public PaymentAndNotificationScheduler(PaymentAttemptRepository attemptRepository,
                                           SalonPaymentSettingsRepository paymentSettingsRepository,
                                           EmailNotificationRepository notificationRepository,
                                           BookingRepository bookingRepository,
                                           BookingNotificationService bookingNotificationService,
                                           EmailService emailService) {
        this.attemptRepository = attemptRepository;
        this.paymentSettingsRepository = paymentSettingsRepository;
        this.notificationRepository = notificationRepository;
        this.bookingRepository = bookingRepository;
        this.bookingNotificationService = bookingNotificationService;
        this.emailService = emailService;
    }

    @Scheduled(fixedDelay = 60_000)
    @Transactional(readOnly = true)
    public void escalateOverdueManualReviews() {
        SalonPaymentSettings settings = paymentSettingsRepository.findTopByActiveTrueOrderByIdAsc().orElse(null);
        if (settings == null) {
            return;
        }
        Instant cutoff = Instant.now().minusSeconds(settings.getReviewEscalationMinutes() * 60L);
        List<PaymentAttempt> overdue = attemptRepository.findOverdueUnderReview(cutoff);
        for (PaymentAttempt attempt : overdue) {
            try {
                bookingNotificationService.notifyOverduePaymentReview(attempt);
            } catch (Exception ex) {
                log.warn("Failed to escalate overdue payment attempt {}: {}", attempt.getId(), ex.getMessage());
            }
        }
    }

    @Scheduled(fixedDelay = 120_000)
    public void retryFailedEmails() {
        List<EmailNotification> due = notificationRepository
                .findTop50ByStatusAndNextRetryAtLessThanEqualOrderByCreatedAtAsc(
                        NotificationStatus.FAILED, Instant.now());
        for (EmailNotification record : due) {
            try {
                emailService.retryNotification(record);
            } catch (Exception ex) {
                log.warn("Email retry error for id {}: {}", record.getId(), ex.getMessage());
            }
        }
    }

    @Scheduled(fixedDelay = 300_000)
    @Transactional(readOnly = true)
    public void sendAppointmentReminders() {
        Instant now = Instant.now();
        // 24-hour reminder window (23.5h - 24.5h ahead)
        sendRemindersInWindow(now.plusSeconds(23 * 3600 + 1800), now.plusSeconds(24 * 3600 + 1800), "24H");
        // 2-hour reminder window (1.5h - 2.5h ahead)
        sendRemindersInWindow(now.plusSeconds(5400), now.plusSeconds(9000), "2H");
    }

    private void sendRemindersInWindow(Instant start, Instant end, String type) {
        List<Booking> due = bookingRepository.findByStatusAndAppointmentStartBetween(
                BookingStatus.CONFIRMED, start, end);
        for (Booking b : due) {
            try {
                bookingNotificationService.sendAppointmentReminder(b, type);
            } catch (Exception ex) {
                log.warn("Failed {} reminder for booking {}: {}", type, b.getId(), ex.getMessage());
            }
        }
    }
}
