package com.salonease.notification.service;

import com.salonease.notification.entity.EmailNotification;
import com.salonease.notification.entity.NotificationStatus;
import com.salonease.notification.repository.EmailNotificationRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final EmailNotificationRepository notificationRepository;

    @Value("${spring.mail.host:localhost}")
    private String smtpHost;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${salonease.mail.from:no-reply@salonease.local}")
    private String fromAddress;

    public EmailService(JavaMailSender mailSender,
                        EmailNotificationRepository notificationRepository) {
        this.mailSender = mailSender;
        this.notificationRepository = notificationRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendOtpEmail(String recipientEmail, String fullName, String otpCode) {
        String subject = "SalonEase — Verify Your Email Address";
        String html = buildOtpHtml(fullName, otpCode);
        dispatchAndRecord(
                recipientEmail,
                subject,
                "EMAIL_VERIFICATION_OTP",
                "{\"recipient\":\"" + sanitizeJson(recipientEmail) + "\"}",
                html,
                null,
                null,
                "OTP-" + UUID.randomUUID()
        );
    }

    /**
     * Records and delivers a deduplicated transactional notification in an independent
     * transaction so email delivery errors never roll back confirmed bookings or payments.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendNotificationSafe(String recipientEmail,
                                     String subject,
                                     String templateName,
                                     String htmlBody,
                                     Long bookingId,
                                     Long attemptId,
                                     String dedupKey) {
        if (dedupKey != null && notificationRepository.existsByDedupKey(dedupKey)) {
            return;
        }
        dispatchAndRecord(
                recipientEmail,
                subject,
                templateName,
                "{\"bookingId\":" + bookingId + ",\"attemptId\":" + attemptId + "}",
                htmlBody,
                bookingId,
                attemptId,
                dedupKey
        );
    }

    @Transactional
    public void retryNotification(EmailNotification record) {
        if (!isSmtpConfigured()) {
            return;
        }
        record.setAttemptCount(record.getAttemptCount() + 1);
        try {
            deliverHtml(record.getRecipientEmail(), record.getSubject(),
                    "<p>" + escapeHtml(record.getSubject()) + "</p>");
            record.setStatus(NotificationStatus.SENT);
            record.setSentAt(Instant.now());
            record.setLastError(null);
            record.setNextRetryAt(null);
        } catch (Exception ex) {
            record.setStatus(NotificationStatus.FAILED);
            record.setLastError("Retry failed: " + ex.getClass().getSimpleName());
            record.setNextRetryAt(record.getAttemptCount() >= 5 ? null : Instant.now().plus(10, ChronoUnit.MINUTES));
        }
        notificationRepository.save(record);
    }

    private void dispatchAndRecord(String recipientEmail,
                                   String subject,
                                   String templateName,
                                   String payloadJson,
                                   String htmlBody,
                                   Long bookingId,
                                   Long attemptId,
                                   String dedupKey) {
        EmailNotification record = new EmailNotification();
        record.setRecipientEmail(recipientEmail);
        record.setSubject(subject);
        record.setTemplateName(templateName);
        record.setPayloadJson(payloadJson);
        record.setRelatedBookingId(bookingId);
        record.setRelatedPaymentAttemptId(attemptId);
        record.setDedupKey(dedupKey);
        record.setAttemptCount(1);

        if (!isSmtpConfigured()) {
            record.setStatus(NotificationStatus.SKIPPED_NO_SMTP);
            record.setLastError("SMTP server not configured in current environment");
            notificationRepository.save(record);
            log.info("Notification {} recorded as SKIPPED_NO_SMTP for {}", templateName, recipientEmail);
            return;
        }

        try {
            deliverHtml(recipientEmail, subject, htmlBody);
            record.setStatus(NotificationStatus.SENT);
            record.setSentAt(Instant.now());
            notificationRepository.save(record);
            log.info("Notification {} sent to {}", templateName, recipientEmail);
        } catch (Exception ex) {
            record.setStatus(NotificationStatus.FAILED);
            record.setLastError("SMTP delivery failed: " + ex.getClass().getSimpleName());
            record.setNextRetryAt(Instant.now().plus(5, ChronoUnit.MINUTES));
            notificationRepository.save(record);
            log.warn("Failed to deliver {} to {}: {}", templateName, recipientEmail, ex.getClass().getSimpleName());
        }
    }

    private boolean isSmtpConfigured() {
        return smtpHost != null && !smtpHost.isBlank()
                && !"localhost".equalsIgnoreCase(smtpHost)
                && smtpUsername != null && !smtpUsername.isBlank();
    }

    private void deliverHtml(String recipientEmail, String subject, String html) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
        helper.setFrom(fromAddress);
        helper.setTo(recipientEmail);
        helper.setSubject(subject);
        helper.setText(html, true);
        mailSender.send(message);
    }

    private String buildOtpHtml(String fullName, String otpCode) {
        String safeName = escapeHtml(fullName == null ? "Guest" : fullName);
        return """
                <div style="font-family: Arial, sans-serif; max-width: 520px; margin: 0 auto; padding: 24px; background: #FAF7F2; color: #1F1D1B;">
                  <h2 style="margin-top: 0; color: #1F1D1B;">Welcome to SalonEase</h2>
                  <p>Hello %s,</p>
                  <p>Please use the verification code below to verify your email address. This code expires in 10 minutes.</p>
                  <div style="margin: 24px 0; padding: 16px; background: #FFFDF9; border: 1px solid #EFE8DC; text-align: center; font-size: 28px; font-weight: bold; letter-spacing: 6px;">
                    %s
                  </div>
                  <p style="font-size: 12px; color: #7A7067;">If you did not create a SalonEase account, you can safely ignore this message.</p>
                </div>
                """.formatted(safeName, escapeHtml(otpCode));
    }

    public static String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static String sanitizeJson(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
