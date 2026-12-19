package com.salonease.payment.service;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.service.BookingService;
import com.salonease.exception.*;
import com.salonease.notification.service.BookingNotificationService;
import com.salonease.payment.audit.PaymentAuditService;
import com.salonease.payment.dto.PaymentAttemptResponse;
import com.salonease.payment.dto.PaymentRecordResponse;
import com.salonease.payment.entity.*;
import com.salonease.payment.qr.UpiQrService;
import com.salonease.payment.repository.PaymentAttemptRepository;
import com.salonease.payment.repository.PaymentRepository;
import com.salonease.payment.repository.SalonPaymentSettingsRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class PaymentService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern UTR_PATTERN = Pattern.compile("^[A-Z0-9_-]{6,64}$");

    private final PaymentAttemptRepository attemptRepository;
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final SalonPaymentSettingsRepository paymentSettingsRepository;
    private final UpiQrService upiQrService;
    private final EvidenceStorageService evidenceStorageService;
    private final PaymentAuditService auditService;
    private final BookingService bookingService;
    private final BookingNotificationService notificationService;

    public PaymentService(PaymentAttemptRepository attemptRepository,
                          PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          SalonPaymentSettingsRepository paymentSettingsRepository,
                          UpiQrService upiQrService,
                          EvidenceStorageService evidenceStorageService,
                          PaymentAuditService auditService,
                          BookingService bookingService,
                          BookingNotificationService notificationService) {
        this.attemptRepository = attemptRepository;
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.paymentSettingsRepository = paymentSettingsRepository;
        this.upiQrService = upiQrService;
        this.evidenceStorageService = evidenceStorageService;
        this.auditService = auditService;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public PaymentAttemptResponse generateAdvanceQr(Long customerId, Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new ForbiddenException("FORBIDDEN", "You do not own this booking");
        }
        if (booking.getStatus() == BookingStatus.EXPIRED) {
            throw new BadRequestException("HOLD_EXPIRED", "This booking hold has expired. Please select a new slot.");
        }
        if (booking.getStatus() != BookingStatus.PAYMENT_REQUIRED) {
            throw new BadRequestException("INVALID_BOOKING_STATE",
                    "Advance payment QR is only available when booking requires payment");
        }
        if (paymentRepository.existsByBookingIdAndPaymentType(booking.getId(), PaymentType.ADVANCE)) {
            throw new ConflictException("PAYMENT_ALREADY_APPROVED", "Advance payment has already been verified");
        }

        Instant now = Instant.now();
        if (booking.getHoldExpiresAt() != null && !booking.getHoldExpiresAt().isAfter(now)) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            attemptRepository.expireCreatedAttemptsForBooking(booking.getId());
            bookingService.recordHistory(booking, BookingStatus.PAYMENT_REQUIRED, BookingStatus.EXPIRED,
                    booking.getCustomer(), "Hold expired before QR generation");
            throw new BadRequestException("HOLD_EXPIRED", "This booking hold has expired. Please select a new slot.");
        }

        SalonPaymentSettings settings = paymentSettingsRepository.findTopByActiveTrueOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Active payment settings missing"));

        // Reuse an active unexpired CREATED attempt for the same booking if one already exists
        var existingActive = attemptRepository.findActiveByBookingIdAndStatusForUpdate(
                booking.getId(), PaymentAttemptStatus.CREATED).stream().findFirst();
        if (existingActive.isPresent() && existingActive.get().getExpiresAt().isAfter(now)) {
            PaymentAttempt attempt = existingActive.get();
            String qr = upiQrService.generateQrDataUrl(attempt.getUpiUri());
            return PaymentAttemptResponse.from(attempt, qr, settings.getPaymentInstructions());
        }

        long attemptCount = attemptRepository.countByBookingId(booking.getId());
        if (attemptCount >= settings.getMaxPaymentRetries()) {
            throw new BadRequestException("MAX_PAYMENT_RETRIES_EXCEEDED",
                    "Maximum payment attempts reached for this booking");
        }

        String attemptRef = generateAttemptReference(booking.getBookingReference(), attemptCount + 1);
        String upiUri = upiQrService.buildUpiUri(
                settings.getMerchantUpiId(),
                settings.getMerchantDisplayName(),
                booking.getAdvanceRequired(),
                attemptRef,
                "SalonEase Advance " + booking.getBookingReference()
        );

        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setBooking(booking);
        attempt.setAttemptReference(attemptRef);
        attempt.setMerchantUpiIdSnapshot(settings.getMerchantUpiId());
        attempt.setMerchantNameSnapshot(settings.getMerchantDisplayName());
        attempt.setExpectedAmount(booking.getAdvanceRequired());
        attempt.setUpiUri(upiUri);
        attempt.setExpiresAt(booking.getHoldExpiresAt() != null
                ? booking.getHoldExpiresAt()
                : now.plusSeconds(settings.getHoldDurationMinutes() * 60L));
        attempt.setStatus(PaymentAttemptStatus.CREATED);

        PaymentAttempt saved = attemptRepository.save(attempt);
        auditService.log(booking.getId(), saved.getId(), null, customerId,
                "PAYMENT_ATTEMPT_CREATED",
                "Generated unique UPI QR attempt " + attemptRef + " for ₹" + booking.getAdvanceRequired());

        String qr = upiQrService.generateQrDataUrl(upiUri);
        return PaymentAttemptResponse.from(saved, qr, settings.getPaymentInstructions());
    }

    @Transactional(readOnly = true)
    public PaymentAttemptResponse getPaymentAttempt(Long attemptId, Long actorId, boolean isAdmin) {
        PaymentAttempt attempt = attemptRepository.findByIdWithBookingDetails(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found"));
        if (!isAdmin && !attempt.getBooking().getCustomer().getId().equals(actorId)) {
            throw new ForbiddenException("FORBIDDEN", "You do not have permission to view this payment attempt");
        }
        SalonPaymentSettings settings = paymentSettingsRepository.findTopByActiveTrueOrderByIdAsc().orElse(null);
        String qr = attempt.getStatus() == PaymentAttemptStatus.CREATED
                ? upiQrService.generateQrDataUrl(attempt.getUpiUri())
                : null;
        return PaymentAttemptResponse.from(
                attempt, qr, settings != null ? settings.getPaymentInstructions() : null);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public PaymentAttemptResponse submitTransactionReference(Long attemptId,
                                                             Long customerId,
                                                             String rawTransactionReference,
                                                             Instant customerPaidAt,
                                                             MultipartFile evidence) {
        PaymentAttempt attempt = attemptRepository.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_ATTEMPT_NOT_FOUND", "Payment attempt not found"));
        Booking booking = bookingRepository.findByIdForUpdate(attempt.getBooking().getId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new ForbiddenException("FORBIDDEN", "You do not own this payment attempt");
        }
        if (attempt.getStatus() == PaymentAttemptStatus.UNDER_REVIEW || attempt.getStatus() == PaymentAttemptStatus.SUBMITTED) {
            throw new ConflictException("PAYMENT_ALREADY_SUBMITTED", "Payment reference has already been submitted for review");
        }
        if (attempt.getStatus() == PaymentAttemptStatus.APPROVED) {
            throw new ConflictException("PAYMENT_ALREADY_APPROVED", "Payment has already been approved");
        }
        if (attempt.getStatus() != PaymentAttemptStatus.CREATED) {
            throw new BadRequestException("PAYMENT_ATTEMPT_EXPIRED",
                    "This payment attempt is no longer active (" + attempt.getStatus() + ")");
        }

        Instant now = Instant.now();
        if (attempt.getExpiresAt().isBefore(now)) {
            attempt.setStatus(PaymentAttemptStatus.EXPIRED);
            attemptRepository.save(attempt);
            if (booking.getStatus() == BookingStatus.PAYMENT_REQUIRED) {
                booking.setStatus(BookingStatus.EXPIRED);
                bookingRepository.save(booking);
                bookingService.recordHistory(booking, BookingStatus.PAYMENT_REQUIRED, BookingStatus.EXPIRED,
                        booking.getCustomer(), "Payment attempt expired before UTR submission");
            }
            throw new BadRequestException("PAYMENT_ATTEMPT_EXPIRED",
                    "Your 5-minute payment window expired. Please reserve a new slot.");
        }

        String normalizedUtr = normalizeAndValidateUtr(rawTransactionReference);
        if (attemptRepository.existsByNormalizedTransactionReference(normalizedUtr)) {
            throw new ConflictException("DUPLICATE_TRANSACTION_REFERENCE",
                    "This UPI transaction reference has already been submitted for another payment");
        }

        String evidencePath = evidenceStorageService.storePaymentEvidence(evidence);

        attempt.setTransactionReference(rawTransactionReference.trim());
        attempt.setNormalizedTransactionReference(normalizedUtr);
        attempt.setCustomerPaidAt(customerPaidAt);
        attempt.setSubmittedAt(now);
        attempt.setEvidencePath(evidencePath);
        attempt.setStatus(PaymentAttemptStatus.UNDER_REVIEW);

        try {
            attemptRepository.saveAndFlush(attempt);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("DUPLICATE_TRANSACTION_REFERENCE",
                    "This UPI transaction reference has already been submitted for another payment");
        }

        BookingStatus previousStatus = booking.getStatus();
        booking.setStatus(BookingStatus.PAYMENT_SUBMITTED);
        booking.setPaymentStatus(PaymentStatus.UNDER_REVIEW);
        bookingRepository.save(booking);

        bookingService.recordHistory(booking, previousStatus, BookingStatus.PAYMENT_SUBMITTED,
                booking.getCustomer(), "Customer submitted UPI reference " + normalizedUtr + " for manual review");

        auditService.log(booking.getId(), attempt.getId(), null, customerId,
                "UTR_SUBMITTED_FOR_REVIEW",
                "Submitted UTR " + normalizedUtr + (evidencePath != null ? " with screenshot evidence" : ""));

        notificationService.notifyPaymentSubmitted(booking, attempt);

        SalonPaymentSettings settings = paymentSettingsRepository.findTopByActiveTrueOrderByIdAsc().orElse(null);
        return PaymentAttemptResponse.from(attempt, null,
                settings != null ? settings.getPaymentInstructions() : null);
    }

    @Transactional(readOnly = true)
    public List<PaymentRecordResponse> listMyPayments(Long customerId) {
        return paymentRepository.findAllByCustomerIdWithBooking(customerId).stream()
                .map(PaymentRecordResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentAttemptResponse> listAttemptsForBooking(Long bookingId, Long actorId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));
        if (!isAdmin && !booking.getCustomer().getId().equals(actorId)) {
            throw new ForbiddenException("FORBIDDEN", "Access denied");
        }
        return attemptRepository.findAllByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .map(a -> PaymentAttemptResponse.from(a, null, null))
                .toList();
    }

    private static String normalizeAndValidateUtr(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("INVALID_TRANSACTION_REFERENCE", "UPI transaction reference / UTR is required");
        }
        String normalized = raw.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (!UTR_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException("INVALID_TRANSACTION_REFERENCE",
                    "Transaction reference must be 6–64 alphanumeric characters");
        }
        return normalized;
    }

    private static String generateAttemptReference(String bookingRef, long attemptNumber) {
        String rand = String.format("%04X", RANDOM.nextInt(0x10000));
        return bookingRef + "-P" + attemptNumber + "-" + rand;
    }
}
