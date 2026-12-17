package com.salonease.payment.verification;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.service.BookingService;
import com.salonease.common.AdminAuditLog;
import com.salonease.common.AdminAuditLogRepository;
import com.salonease.exception.BadRequestException;
import com.salonease.exception.ConflictException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.notification.service.BookingNotificationService;
import com.salonease.payment.audit.PaymentAuditService;
import com.salonease.payment.dto.*;
import com.salonease.payment.entity.*;
import com.salonease.payment.repository.*;
import com.salonease.payment.service.EvidenceStorageService;
import com.salonease.user.entity.User;
import com.salonease.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AdminPaymentService {

    private static final DateTimeFormatter RECEIPT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final PaymentAttemptRepository attemptRepository;
    private final PaymentVerificationRepository verificationRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentAuditLogRepository auditLogRepository;
    private final BookingRepository bookingRepository;
    private final SalonPaymentSettingsRepository paymentSettingsRepository;
    private final UserRepository userRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;
    private final PaymentAuditService paymentAuditService;
    private final BookingService bookingService;
    private final BookingNotificationService notificationService;
    private final EvidenceStorageService evidenceStorageService;

    public AdminPaymentService(PaymentAttemptRepository attemptRepository,
                               PaymentVerificationRepository verificationRepository,
                               PaymentRepository paymentRepository,
                               PaymentAuditLogRepository auditLogRepository,
                               BookingRepository bookingRepository,
                               SalonPaymentSettingsRepository paymentSettingsRepository,
                               UserRepository userRepository,
                               AdminAuditLogRepository adminAuditLogRepository,
                               PaymentAuditService paymentAuditService,
                               BookingService bookingService,
                               BookingNotificationService notificationService,
                               EvidenceStorageService evidenceStorageService) {
        this.attemptRepository = attemptRepository;
        this.verificationRepository = verificationRepository;
        this.paymentRepository = paymentRepository;
        this.auditLogRepository = auditLogRepository;
        this.bookingRepository = bookingRepository;
        this.paymentSettingsRepository = paymentSettingsRepository;
        this.userRepository = userRepository;
        this.adminAuditLogRepository = adminAuditLogRepository;
        this.paymentAuditService = paymentAuditService;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
        this.evidenceStorageService = evidenceStorageService;
    }

    @Transactional(readOnly = true)
    public List<AdminPaymentDetailResponse> listPendingVerifications() {
        SalonPaymentSettings settings = getActiveSettings();
        Instant escalationCutoff = Instant.now().minusSeconds(settings.getReviewEscalationMinutes() * 60L);
        return attemptRepository.findAllByStatusWithDetails(PaymentAttemptStatus.UNDER_REVIEW).stream()
                .map(attempt -> {
                    boolean overdue = attempt.getSubmittedAt() != null && attempt.getSubmittedAt().isBefore(escalationCutoff);
                    return AdminPaymentDetailResponse.from(attempt, overdue, null, List.of());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminPaymentDetailResponse> listVerificationHistory() {
        List<PaymentAttempt> reviewed = attemptRepository.findAllByStatusInWithDetails(
                List.of(PaymentAttemptStatus.APPROVED, PaymentAttemptStatus.REJECTED));
        return reviewed.stream()
                .map(attempt -> {
                    PaymentVerification verification = verificationRepository.findByPaymentAttemptId(attempt.getId()).orElse(null);
                    return AdminPaymentDetailResponse.from(attempt, false, verification, List.of());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminPaymentDetailResponse getPaymentDetail(Long attemptId) {
        PaymentAttempt attempt = attemptRepository.findByIdWithBookingDetails(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found"));
        SalonPaymentSettings settings = getActiveSettings();
        Instant cutoff = Instant.now().minusSeconds(settings.getReviewEscalationMinutes() * 60L);
        boolean overdue = attempt.getStatus() == PaymentAttemptStatus.UNDER_REVIEW
                && attempt.getSubmittedAt() != null
                && attempt.getSubmittedAt().isBefore(cutoff);
        PaymentVerification verification = verificationRepository.findByPaymentAttemptId(attempt.getId()).orElse(null);
        List<PaymentAuditLog> logs = auditLogRepository.findAllByBookingIdOrderByCreatedAtAsc(attempt.getBooking().getId());
        return AdminPaymentDetailResponse.from(attempt, overdue, verification, logs);
    }

    @Transactional(readOnly = true)
    public EvidenceStorageService.LoadedEvidence loadEvidence(Long attemptId) {
        PaymentAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found"));
        return evidenceStorageService.loadEvidence(attempt.getEvidencePath());
    }

    @Transactional
    public AdminPaymentDetailResponse approvePayment(Long attemptId,
                                                     Long adminId,
                                                     ApprovePaymentRequest request,
                                                     String clientIp) {
        PaymentAttempt attempt = attemptRepository.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found"));
        Booking booking = bookingRepository.findByIdForUpdate(attempt.getBooking().getId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        // Idempotency: repeated approval for an already-approved attempt returns cleanly without duplicates
        if (attempt.getStatus() == PaymentAttemptStatus.APPROVED) {
            return getPaymentDetail(attempt.getId());
        }

        if (attempt.getStatus() != PaymentAttemptStatus.UNDER_REVIEW) {
            throw new BadRequestException("INVALID_PAYMENT_STATE",
                    "Only UNDER_REVIEW payments can be approved (current: " + attempt.getStatus() + ")");
        }

        if (paymentRepository.existsByBookingIdAndPaymentType(booking.getId(), PaymentType.ADVANCE)) {
            throw new ConflictException("PAYMENT_ALREADY_APPROVED",
                    "An advance payment has already been verified for this booking");
        }

        if (request.actualCreditedAmount().compareTo(attempt.getExpectedAmount()) < 0) {
            throw new BadRequestException("CREDITED_AMOUNT_MISMATCH",
                    "Actual credited amount (₹" + request.actualCreditedAmount()
                            + ") is less than expected advance (₹" + attempt.getExpectedAmount() + ")");
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Admin user not found"));
        Instant now = Instant.now();

        PaymentVerification verification = new PaymentVerification();
        verification.setPaymentAttempt(attempt);
        verification.setAdmin(admin);
        verification.setDecision(PaymentVerificationDecision.APPROVED);
        verification.setExpectedAmount(attempt.getExpectedAmount());
        verification.setActualCreditedAmount(request.actualCreditedAmount());
        verification.setVerificationNotes(trimOrNull(request.verificationNotes()));
        verification.setVerifiedAt(now);
        verificationRepository.save(verification);

        Payment advancePayment = new Payment();
        advancePayment.setBooking(booking);
        advancePayment.setPaymentAttempt(attempt);
        advancePayment.setAdvanceBookingGuard(booking.getId());
        advancePayment.setPaymentType(PaymentType.ADVANCE);
        advancePayment.setAmount(request.actualCreditedAmount());
        advancePayment.setMethod(PaymentMethod.UPI);
        advancePayment.setTransactionReference(attempt.getTransactionReference());
        advancePayment.setStatus(PaymentRecordStatus.VERIFIED);
        advancePayment.setReceiptNumber(generateReceiptNumber(booking.getId(), now));
        advancePayment.setReceivedAt(now);
        advancePayment.setReceivedBy(admin);
        advancePayment.setNotes(trimOrNull(request.verificationNotes()));
        Payment savedPayment = paymentRepository.save(advancePayment);

        attempt.setStatus(PaymentAttemptStatus.APPROVED);
        attemptRepository.save(attempt);

        BookingStatus previousStatus = booking.getStatus();
        BigDecimal newBalance = booking.getTotalAmount().subtract(request.actualCreditedAmount()).max(BigDecimal.ZERO);
        booking.setAdvancePaid(request.actualCreditedAmount());
        booking.setBalanceDue(newBalance);
        booking.setPaymentStatus(PaymentStatus.ADVANCE_PAID);
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        bookingService.recordHistory(booking, previousStatus, BookingStatus.CONFIRMED, admin,
                "Advance UPI payment manually verified (UTR: " + attempt.getTransactionReference() + ")");

        paymentAuditService.log(booking.getId(), attempt.getId(), savedPayment.getId(), adminId,
                "ADMIN_PAYMENT_APPROVED",
                "Verified ₹" + request.actualCreditedAmount() + " for UTR " + attempt.getTransactionReference());

        recordAdminAudit(adminId, "PAYMENT_ATTEMPT", attempt.getId(), "APPROVE_PAYMENT",
                "Approved advance payment for booking " + booking.getBookingReference(), clientIp);

        notificationService.notifyBookingConfirmed(booking, attempt);
        return getPaymentDetail(attempt.getId());
    }

    @Transactional
    public AdminPaymentDetailResponse rejectPayment(Long attemptId,
                                                    Long adminId,
                                                    RejectPaymentRequest request,
                                                    String clientIp) {
        PaymentAttempt attempt = attemptRepository.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found"));
        Booking booking = bookingRepository.findByIdForUpdate(attempt.getBooking().getId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (attempt.getStatus() == PaymentAttemptStatus.REJECTED) {
            return getPaymentDetail(attempt.getId());
        }
        if (attempt.getStatus() == PaymentAttemptStatus.APPROVED) {
            throw new ConflictException("PAYMENT_ALREADY_APPROVED", "Approved payments cannot be rejected");
        }
        if (attempt.getStatus() != PaymentAttemptStatus.UNDER_REVIEW) {
            throw new BadRequestException("INVALID_PAYMENT_STATE",
                    "Only UNDER_REVIEW payments can be rejected (current: " + attempt.getStatus() + ")");
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Admin user not found"));
        Instant now = Instant.now();

        PaymentVerification verification = new PaymentVerification();
        verification.setPaymentAttempt(attempt);
        verification.setAdmin(admin);
        verification.setDecision(PaymentVerificationDecision.REJECTED);
        verification.setExpectedAmount(attempt.getExpectedAmount());
        verification.setRejectionReason(request.rejectionReason().trim());
        verification.setVerificationNotes(trimOrNull(request.verificationNotes()));
        verification.setVerifiedAt(now);
        verificationRepository.save(verification);

        attempt.setStatus(PaymentAttemptStatus.REJECTED);
        attemptRepository.save(attempt);

        SalonPaymentSettings settings = getActiveSettings();
        long attemptsSoFar = attemptRepository.countByBookingId(booking.getId());
        boolean canRetry = attemptsSoFar < settings.getMaxPaymentRetries();

        BookingStatus previousStatus = booking.getStatus();
        booking.setPaymentStatus(PaymentStatus.REJECTED);
        if (canRetry) {
            booking.setStatus(BookingStatus.PAYMENT_REQUIRED);
            booking.setHoldExpiresAt(now.plusSeconds(settings.getHoldDurationMinutes() * 60L));
        } else {
            booking.setStatus(BookingStatus.CANCELLED);
        }
        bookingRepository.save(booking);

        bookingService.recordHistory(booking, previousStatus, booking.getStatus(), admin,
                "Payment rejected: " + request.rejectionReason().trim()
                        + (canRetry ? " (retry permitted)" : " (max retries reached)"));

        paymentAuditService.log(booking.getId(), attempt.getId(), null, adminId,
                "ADMIN_PAYMENT_REJECTED",
                "Rejected UTR " + attempt.getTransactionReference() + ": " + request.rejectionReason().trim());

        recordAdminAudit(adminId, "PAYMENT_ATTEMPT", attempt.getId(), "REJECT_PAYMENT",
                "Rejected payment for booking " + booking.getBookingReference() + ": " + request.rejectionReason(),
                clientIp);

        notificationService.notifyPaymentRejected(booking, attempt, request.rejectionReason().trim(), canRetry);
        return getPaymentDetail(attempt.getId());
    }

    @Transactional(readOnly = true)
    public PaymentSettingsDto getPaymentSettings() {
        return PaymentSettingsDto.from(getActiveSettings());
    }

    @Transactional
    public PaymentSettingsDto updatePaymentSettings(Long adminId, PaymentSettingsDto dto, String clientIp) {
        SalonPaymentSettings settings = getActiveSettings();
        settings.setMerchantUpiId(dto.merchantUpiId().trim());
        settings.setMerchantDisplayName(dto.merchantDisplayName().trim());
        settings.setAdvancePercentage(dto.advancePercentage());
        settings.setMinimumAdvanceAmount(dto.minimumAdvanceAmount());
        settings.setPaymentInstructions(trimOrNull(dto.paymentInstructions()));
        settings.setReviewEscalationMinutes(dto.reviewEscalationMinutes());
        settings.setMaxPaymentRetries(dto.maxPaymentRetries());
        settings.setHoldDurationMinutes(dto.holdDurationMinutes());
        settings.setUpdatedBy(adminId);
        settings.setUpdatedAt(Instant.now());
        SalonPaymentSettings saved = paymentSettingsRepository.save(settings);

        recordAdminAudit(adminId, "SALON_PAYMENT_SETTINGS", saved.getId(), "UPDATE_PAYMENT_SETTINGS",
                "Updated merchant UPI settings and advance policy", clientIp);
        return PaymentSettingsDto.from(saved);
    }

    private SalonPaymentSettings getActiveSettings() {
        return paymentSettingsRepository.findTopByActiveTrueOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Active salon payment settings missing"));
    }

    private void recordAdminAudit(Long adminId, String entityType, Long entityId, String action, String details, String ip) {
        AdminAuditLog log = new AdminAuditLog();
        log.setAdminId(adminId);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setDetails(details);
        log.setIpAddress(ip);
        adminAuditLogRepository.save(log);
    }

    private static String generateReceiptNumber(Long bookingId, Instant now) {
        return "RCPT-" + RECEIPT_DATE.format(now) + "-" + bookingId + "-" + (System.nanoTime() % 10000);
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
