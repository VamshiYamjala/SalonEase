package com.salonease.notification;

import com.salonease.notification.entity.EmailNotification;
import com.salonease.notification.entity.NotificationStatus;
import com.salonease.notification.repository.EmailNotificationRepository;
import com.salonease.notification.service.EmailService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private EmailNotificationRepository notificationRepository;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, notificationRepository);
        lenient().when(notificationRepository.save(any(EmailNotification.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void treatsPlaceholderCredentialsAsUnconfiguredAndRecordsSkippedNoSmtp() {
        ReflectionTestUtils.setField(emailService, "smtpHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpUsername", "your-email@gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpPassword", "your-gmail-app-password");
        ReflectionTestUtils.setField(emailService, "fromAddress", "your-email@gmail.com");

        assertThat(emailService.isSmtpConfigured()).isFalse();

        NotificationStatus status = emailService.sendOtpEmail("customer@example.com", "Asha Rao", "123456");

        assertThat(status).isEqualTo(NotificationStatus.SKIPPED_NO_SMTP);
        verify(mailSender, never()).send(any(MimeMessage.class));

        ArgumentCaptor<EmailNotification> captor = ArgumentCaptor.forClass(EmailNotification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SKIPPED_NO_SMTP);
    }

    @Test
    void sendsOtpWhenRealCredentialsConfiguredAndFallsBackFromDefaultLocalSender() throws Exception {
        ReflectionTestUtils.setField(emailService, "smtpHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpUsername", "salonease.owner@gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpPassword", "abcdefghijklmnop");
        ReflectionTestUtils.setField(emailService, "fromAddress", "no-reply@salonease.local");

        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        assertThat(emailService.isSmtpConfigured()).isTrue();

        NotificationStatus status = emailService.sendOtpEmail("customer@example.com", "Asha Rao", "654321");

        assertThat(status).isEqualTo(NotificationStatus.SENT);
        verify(mailSender, times(1)).send(mimeMessage);
        assertThat(mimeMessage.getFrom()[0].toString()).isEqualTo("salonease.owner@gmail.com");
    }

    @Test
    void recordsFailedWithoutRetryScheduleWhenOtpSmtpAuthFails() {
        ReflectionTestUtils.setField(emailService, "smtpHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpUsername", "salonease.owner@gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpPassword", "wrongpassword123");
        ReflectionTestUtils.setField(emailService, "fromAddress", "salonease.owner@gmail.com");

        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailAuthenticationException("535-5.7.8 Username and Password not accepted"))
                .when(mailSender).send(any(MimeMessage.class));

        NotificationStatus status = emailService.sendOtpEmail("customer@example.com", "Asha Rao", "654321");

        assertThat(status).isEqualTo(NotificationStatus.FAILED);
        ArgumentCaptor<EmailNotification> captor = ArgumentCaptor.forClass(EmailNotification.class);
        verify(notificationRepository).save(captor.capture());
        EmailNotification saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(saved.getLastError()).contains("MailAuthenticationException");
        assertThat(saved.getNextRetryAt()).isNull();

        emailService.retryNotification(saved);
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }
}
