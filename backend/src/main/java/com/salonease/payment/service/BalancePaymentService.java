package com.salonease.payment.service;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.SalonSettings;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.repository.SalonSettingsRepository;
import com.salonease.exception.BadRequestException;
import com.salonease.exception.ConflictException;
import com.salonease.exception.ForbiddenException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.notification.service.BookingNotificationService;
import com.salonease.payment.audit.PaymentAuditService;
import com.salonease.payment.dto.PaymentReceiptResponse;
import com.salonease.payment.dto.PaymentRecordResponse;
import com.salonease.payment.dto.RecordBalancePaymentRequest;
import com.salonease.payment.entity.*;
import com.salonease.payment.repository.PaymentRepository;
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
public class BalancePaymentService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final SalonSettingsRepository salonSettingsRepository;
    private final PaymentAuditService auditService;
    private final BookingNotificationService notificationService;

    public BalancePaymentService(BookingRepository bookingRepository,
                                 PaymentRepository paymentRepository,
                                 UserRepository userRepository,
                                 SalonSettingsRepository salonSettingsRepository,
                                 PaymentAuditService auditService,
                                 BookingNotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.salonSettingsRepository = salonSettingsRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PaymentRecordResponse recordBalancePayment(Long actorUserId,
                                                      boolean isAdmin,
                                                      boolean isStaff,
                                                      RecordBalancePaymentRequest request) {
        if (!isAdmin && !isStaff) {
            throw new ForbiddenException("FORBIDDEN", "Only authorized staff or administrators can record balance payments");
        }

        Booking booking = bookingRepository.findByIdForUpdate(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!isAdmin && !booking.getStylist().getUser().getId().equals(actorUserId)) {
            throw new ForbiddenException("FORBIDDEN", "Staff members can only record balance payments for assigned appointments");
        }

        if (booking.getStatus() != BookingStatus.CONFIRMED
                && booking.getStatus() != BookingStatus.IN_PROGRESS
                && booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BadRequestException("INVALID_BOOKING_STATE",
                    "Balance payment can only be recorded for confirmed or completed appointments");
        }

        if (booking.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0
                || booking.getPaymentStatus() == PaymentStatus.FULLY_PAID) {
            throw new ConflictException("BALANCE_ALREADY_PAID", "Remaining balance has already been paid in full");
        }

        if (request.amount().compareTo(booking.getBalanceDue()) > 0) {
            throw new BadRequestException("OVERPAYMENT_NOT_ALLOWED",
                    "Payment amount (₹" + request.amount() + ") exceeds outstanding balance (₹"
                            + booking.getBalanceDue() + ")");
        }

        User receiver = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        Instant now = Instant.now();

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setPaymentAttempt(null);
        payment.setAdvanceBookingGuard(null);
        payment.setPaymentType(PaymentType.BALANCE);
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setTransactionReference(
                request.transactionReference() == null || request.transactionReference().isBlank()
                        ? null : request.transactionReference().trim());
        payment.setStatus(PaymentRecordStatus.RECORDED);
        payment.setReceiptNumber("BAL-" + DATE_FMT.format(now) + "-" + booking.getId() + "-" + (System.nanoTime() % 10000));
        payment.setReceivedAt(now);
        payment.setReceivedBy(receiver);
        payment.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        Payment saved = paymentRepository.save(payment);

        BigDecimal remaining = booking.getBalanceDue().subtract(request.amount()).max(BigDecimal.ZERO);
        booking.setBalanceDue(remaining);
        booking.setPaymentStatus(remaining.compareTo(BigDecimal.ZERO) == 0
                ? PaymentStatus.FULLY_PAID : PaymentStatus.PARTIALLY_PAID);
        bookingRepository.save(booking);

        auditService.log(booking.getId(), null, saved.getId(), actorUserId,
                "BALANCE_PAYMENT_RECORDED",
                "Recorded " + request.method() + " balance payment of ₹" + request.amount()
                        + "; remaining due: ₹" + remaining);

        notificationService.notifyBalanceReceipt(booking, saved);
        return PaymentRecordResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PaymentReceiptResponse getReceiptByPaymentId(Long paymentId,
                                                        Long actorUserId,
                                                        boolean isAdmin,
                                                        boolean isStaff) {
        Payment payment = paymentRepository.findByIdWithBookingDetails(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_NOT_FOUND", "Payment receipt not found"));
        Booking booking = payment.getBooking();
        assertCanViewBooking(booking, actorUserId, isAdmin, isStaff);
        return buildReceipt(payment, booking);
    }

    @Transactional(readOnly = true)
    public List<PaymentReceiptResponse> getReceiptsForBooking(Long bookingId,
                                                              Long actorUserId,
                                                              boolean isAdmin,
                                                              boolean isStaff) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));
        assertCanViewBooking(booking, actorUserId, isAdmin, isStaff);
        List<Payment> payments = paymentRepository.findAllByBookingIdOrderByReceivedAtAsc(bookingId);
        return payments.stream().map(p -> buildReceipt(p, booking)).toList();
    }

    private PaymentReceiptResponse buildReceipt(Payment payment, Booking booking) {
        SalonSettings settings = salonSettingsRepository.findTopByOrderByIdAsc().orElse(null);
        String salonName = settings != null ? settings.getSalonName() : "SalonEase Studio";
        String salonAddress = settings != null ? settings.getAddress() : "";
        String salonPhone = settings != null ? settings.getContactPhone() : "";
        return PaymentReceiptResponse.from(payment, booking, salonName, salonAddress, salonPhone);
    }

    private static void assertCanViewBooking(Booking booking, Long actorUserId, boolean isAdmin, boolean isStaff) {
        boolean isOwner = booking.getCustomer().getId().equals(actorUserId);
        boolean isAssigned = isStaff && booking.getStylist().getUser().getId().equals(actorUserId);
        if (!isOwner && !isAdmin && !isAssigned) {
            throw new ForbiddenException("FORBIDDEN", "You do not have permission to view this receipt");
        }
    }
}
