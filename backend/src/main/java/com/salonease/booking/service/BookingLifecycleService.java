package com.salonease.booking.service;

import com.salonease.booking.dto.*;
import com.salonease.booking.entity.*;
import com.salonease.booking.repository.BookingCancellationRepository;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.repository.RescheduleHistoryRepository;
import com.salonease.booking.repository.SalonSettingsRepository;
import com.salonease.common.AdminAuditLog;
import com.salonease.common.AdminAuditLogRepository;
import com.salonease.exception.BadRequestException;
import com.salonease.exception.ConflictException;
import com.salonease.exception.ForbiddenException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.notification.service.BookingNotificationService;
import com.salonease.payment.entity.*;
import com.salonease.payment.repository.PaymentAttemptRepository;
import com.salonease.payment.repository.PaymentRepository;
import com.salonease.payment.repository.RefundRepository;
import com.salonease.schedule.service.AvailabilityService;
import com.salonease.schedule.service.StaffDayLockService;
import com.salonease.staff.entity.StaffProfile;
import com.salonease.staff.repository.StaffProfileRepository;
import com.salonease.user.entity.User;
import com.salonease.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Service
public class BookingLifecycleService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BookingRepository bookingRepository;
    private final BookingCancellationRepository cancellationRepository;
    private final RescheduleHistoryRepository rescheduleRepository;
    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final SalonSettingsRepository salonSettingsRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final UserRepository userRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;
    private final AvailabilityService availabilityService;
    private final StaffDayLockService staffDayLockService;
    private final BookingService bookingService;
    private final BookingNotificationService notificationService;

    public BookingLifecycleService(BookingRepository bookingRepository,
                                   BookingCancellationRepository cancellationRepository,
                                   RescheduleHistoryRepository rescheduleRepository,
                                   RefundRepository refundRepository,
                                   PaymentRepository paymentRepository,
                                   PaymentAttemptRepository attemptRepository,
                                   SalonSettingsRepository salonSettingsRepository,
                                   StaffProfileRepository staffProfileRepository,
                                   UserRepository userRepository,
                                   AdminAuditLogRepository adminAuditLogRepository,
                                   AvailabilityService availabilityService,
                                   StaffDayLockService staffDayLockService,
                                   BookingService bookingService,
                                   BookingNotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.cancellationRepository = cancellationRepository;
        this.rescheduleRepository = rescheduleRepository;
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.attemptRepository = attemptRepository;
        this.salonSettingsRepository = salonSettingsRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.userRepository = userRepository;
        this.adminAuditLogRepository = adminAuditLogRepository;
        this.availabilityService = availabilityService;
        this.staffDayLockService = staffDayLockService;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
    }

    @Transactional
    public CancellationResponse cancelBooking(Long bookingId,
                                              Long actorUserId,
                                              boolean isAdmin,
                                              CancelBookingRequest request) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!isAdmin && !booking.getCustomer().getId().equals(actorUserId)) {
            throw new ForbiddenException("FORBIDDEN", "You do not have permission to cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.COMPLETED
                || booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.EXPIRED
                || booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new BadRequestException("INVALID_CANCELLATION",
                    "Booking in status " + booking.getStatus() + " cannot be cancelled");
        }

        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        SalonSettings settings = getSalonSettings();
        Instant now = Instant.now();

        boolean hasPaidAdvance = booking.getAdvancePaid().compareTo(BigDecimal.ZERO) > 0;
        long hoursUntilAppointment = Duration.between(now, booking.getAppointmentStart()).toHours();
        boolean withinNotice = hoursUntilAppointment >= settings.getMinCancellationNoticeHours();

        boolean refundEligible = hasPaidAdvance && settings.isAdvanceRefundable() && (withinNotice || isAdmin);
        BigDecimal refundAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (refundEligible) {
            BigDecimal rawRefund = booking.getAdvancePaid()
                    .multiply(settings.getDefaultRefundPercentage())
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            refundAmount = rawRefund.subtract(settings.getCancellationFee()).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            if (refundAmount.compareTo(BigDecimal.ZERO) == 0) {
                refundEligible = false;
            }
        }

        BookingStatus previousStatus = booking.getStatus();
        booking.setStatus(BookingStatus.CANCELLED);
        if (refundEligible) {
            booking.setPaymentStatus(PaymentStatus.REFUND_PENDING);
        } else if (hasPaidAdvance) {
            booking.setPaymentStatus(PaymentStatus.NON_REFUNDABLE);
        }
        bookingRepository.save(booking);
        attemptRepository.expireCreatedAttemptsForBooking(booking.getId());

        BookingCancellation cancellation = new BookingCancellation();
        cancellation.setBooking(booking);
        cancellation.setRequestedBy(actor);
        cancellation.setReason(request.reason().trim());
        cancellation.setPolicyRefundEligible(refundEligible);
        cancellation.setCalculatedRefundAmount(refundAmount);
        cancellation.setStatus(refundEligible ? CancellationStatus.REQUESTED : CancellationStatus.COMPLETED);
        BookingCancellation savedCancellation = cancellationRepository.save(cancellation);

        Refund savedRefund = null;
        if (refundEligible) {
            Payment advancePayment = paymentRepository.findByBookingIdAndPaymentType(booking.getId(), PaymentType.ADVANCE)
                    .orElse(null);
            Refund refund = new Refund();
            refund.setCancellation(savedCancellation);
            refund.setBooking(booking);
            refund.setPayment(advancePayment);
            refund.setAmount(refundAmount);
            refund.setStatus(RefundStatus.PENDING);
            savedRefund = refundRepository.save(refund);
        }

        bookingService.recordHistory(booking, previousStatus, BookingStatus.CANCELLED, actor,
                "Cancelled: " + request.reason().trim());
        notificationService.notifyBookingCancelled(booking, request.reason().trim(), refundEligible);

        return CancellationResponse.from(savedCancellation, savedRefund);
    }

    @Transactional
    public CancellationResponse processRefund(Long cancellationId,
                                              Long adminId,
                                              ProcessRefundRequest request,
                                              String clientIp) {
        BookingCancellation cancellation = cancellationRepository.findById(cancellationId)
                .orElseThrow(() -> new ResourceNotFoundException("CANCELLATION_NOT_FOUND", "Cancellation request not found"));
        Booking booking = bookingRepository.findByIdForUpdate(cancellation.getBooking().getId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));
        Refund refund = refundRepository.findByCancellationId(cancellationId)
                .orElseThrow(() -> new BadRequestException("INVALID_REFUND_REQUEST",
                        "No refundable advance exists for this cancellation"));

        if (refund.getStatus() == RefundStatus.PROCESSED || refund.getStatus() == RefundStatus.REJECTED) {
            return CancellationResponse.from(cancellation, refund);
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Admin not found"));
        Instant now = Instant.now();

        if (request.approve()) {
            if (request.externalRefundReference() == null || request.externalRefundReference().isBlank()) {
                throw new BadRequestException("INVALID_REFUND_REQUEST",
                        "External refund transaction reference is required to confirm refund payout");
            }
            refund.setStatus(RefundStatus.PROCESSED);
            refund.setExternalRefundReference(request.externalRefundReference().trim());
            refund.setMethod(request.method() == null || request.method().isBlank() ? "UPI" : request.method().trim());
            refund.setProcessedBy(admin);
            refund.setProcessedAt(now);
            refund.setNotes(trimOrNull(request.notes()));
            cancellation.setStatus(CancellationStatus.COMPLETED);
            booking.setPaymentStatus(PaymentStatus.REFUNDED);
        } else {
            refund.setStatus(RefundStatus.REJECTED);
            refund.setProcessedBy(admin);
            refund.setProcessedAt(now);
            refund.setNotes(trimOrNull(request.notes()));
            cancellation.setStatus(CancellationStatus.REJECTED);
            booking.setPaymentStatus(PaymentStatus.NON_REFUNDABLE);
        }

        cancellation.setReviewedBy(admin);
        cancellation.setReviewNotes(trimOrNull(request.notes()));
        cancellation.setReviewedAt(now);
        refundRepository.save(refund);
        cancellationRepository.save(cancellation);
        bookingRepository.save(booking);

        AdminAuditLog audit = new AdminAuditLog();
        audit.setAdminId(adminId);
        audit.setEntityType("REFUND");
        audit.setEntityId(refund.getId());
        audit.setAction(request.approve() ? "PROCESS_REFUND" : "REJECT_REFUND");
        audit.setDetails("Refund " + refund.getStatus() + " for booking " + booking.getBookingReference());
        audit.setIpAddress(clientIp);
        adminAuditLogRepository.save(audit);

        notificationService.notifyRefundStatus(
                booking, refund.getStatus().name(), refund.getAmount().toPlainString(), request.notes());
        return CancellationResponse.from(cancellation, refund);
    }

    @Transactional(readOnly = true)
    public List<CancellationResponse> listCancellations() {
        return cancellationRepository.findAllWithDetails().stream()
                .map(c -> CancellationResponse.from(c, refundRepository.findByCancellationId(c.getId()).orElse(null)))
                .toList();
    }

    @Transactional
    public BookingResponse rescheduleBooking(Long bookingId,
                                             Long actorUserId,
                                             boolean isAdmin,
                                             RescheduleBookingRequest request) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!isAdmin && !booking.getCustomer().getId().equals(actorUserId)) {
            throw new ForbiddenException("FORBIDDEN", "You do not own this booking");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.PAYMENT_REQUIRED) {
            throw new BadRequestException("INVALID_RESCHEDULE",
                    "Only confirmed or pending-payment bookings can be rescheduled");
        }

        SalonSettings settings = getSalonSettings();
        Instant now = Instant.now();
        if (!isAdmin) {
            if (booking.getRescheduleCount() >= settings.getMaxReschedulesPerBooking()) {
                throw new BadRequestException("RESCHEDULE_LIMIT_REACHED",
                        "Maximum reschedules (" + settings.getMaxReschedulesPerBooking() + ") reached for this booking");
            }
            long hoursBefore = Duration.between(now, booking.getAppointmentStart()).toHours();
            if (hoursBefore < settings.getAllowRescheduleHoursBefore()) {
                throw new BadRequestException("RESCHEDULE_TOO_LATE",
                        "Appointments must be rescheduled at least " + settings.getAllowRescheduleHoursBefore() + " hours in advance");
            }
        }

        int serviceDuration = booking.getServices().stream().mapToInt(BookingServiceItem::getDurationSnapshot).sum();
        int bufferDuration = booking.getServices().stream().mapToInt(BookingServiceItem::getBufferSnapshot).sum();
        int travelDuration = booking.getHomeServiceAddress() != null
                ? booking.getHomeServiceAddress().getTravelBufferSnapshot() : 0;

        Instant newStart = request.newAppointmentStart();
        Instant newEnd = newStart.plusSeconds(serviceDuration * 60L);
        Instant newBlockStart = newStart.minusSeconds(travelDuration * 60L);
        Instant newBlockEnd = newEnd.plusSeconds((bufferDuration + travelDuration) * 60L);

        Long targetStylistId = request.newStylistId() != null ? request.newStylistId() : booking.getStylist().getId();
        StaffProfile targetStylist = staffProfileRepository.findByIdWithDetails(targetStylistId)
                .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Target stylist not found"));

        ZoneId zone = ZoneId.of(settings.getSalonTimezone());
        LocalDate targetDate = ZonedDateTime.ofInstant(newStart, zone).toLocalDate();
        staffDayLockService.acquireDayLock(targetStylistId, targetDate);

        List<Long> serviceIds = booking.getServices().stream().map(s -> s.getService().getId()).toList();
        boolean free = availabilityService.isStylistAvailableInsideLock(
                targetStylist, serviceIds, booking.getBookingType(), newStart, newBlockStart, newBlockEnd, booking.getId());
        if (!free) {
            throw new ConflictException("SLOT_ALREADY_RESERVED",
                    "Requested reschedule time slot is unavailable");
        }

        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        RescheduleHistory rh = new RescheduleHistory();
        rh.setBooking(booking);
        rh.setPreviousStart(booking.getAppointmentStart());
        rh.setPreviousEnd(booking.getAppointmentEnd());
        rh.setNewStart(newStart);
        rh.setNewEnd(newEnd);
        rh.setPreviousStylistId(booking.getStylist().getId());
        rh.setNewStylistId(targetStylist.getId());
        rh.setRescheduledBy(actor);
        rh.setReason(trimOrNull(request.reason()));
        rescheduleRepository.save(rh);

        booking.setStylist(targetStylist);
        booking.setAppointmentStart(newStart);
        booking.setAppointmentEnd(newEnd);
        booking.setEffectiveBlockStart(newBlockStart);
        booking.setEffectiveBlockEnd(newBlockEnd);
        booking.setRescheduleCount(booking.getRescheduleCount() + 1);
        bookingRepository.save(booking);

        bookingService.recordHistory(booking, booking.getStatus(), booking.getStatus(), actor,
                "Rescheduled to " + newStart);
        notificationService.notifyBookingRescheduled(booking);

        return BookingResponse.from(bookingRepository.findByIdWithDetails(booking.getId()).orElse(booking));
    }

    @Transactional
    public BookingResponse updateAppointmentStatus(Long bookingId,
                                                     Long actorUserId,
                                                     boolean isAdmin,
                                                     boolean isStaff,
                                                     UpdateBookingStatusRequest request) {
        if (!isAdmin && !isStaff) {
            throw new ForbiddenException("FORBIDDEN", "Access denied");
        }
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!isAdmin && !booking.getStylist().getUser().getId().equals(actorUserId)) {
            throw new ForbiddenException("FORBIDDEN", "Staff can only update appointments assigned to them");
        }

        BookingStatus current = booking.getStatus();
        BookingStatus target = request.status();
        validateStatusTransition(current, target);

        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        booking.setStatus(target);
        if (target == BookingStatus.NO_SHOW && booking.getAdvancePaid().compareTo(BigDecimal.ZERO) > 0) {
            booking.setPaymentStatus(PaymentStatus.NON_REFUNDABLE);
        }
        bookingRepository.save(booking);

        bookingService.recordHistory(booking, current, target, actor,
                trimOrNull(request.reason()) != null ? request.reason().trim() : "Status updated to " + target);

        if (target == BookingStatus.COMPLETED) {
            notificationService.notifyServiceCompleted(booking);
        }

        return BookingResponse.from(bookingRepository.findByIdWithDetails(booking.getId()).orElse(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listStaffAppointments(Long staffUserId) {
        StaffProfile profile = staffProfileRepository.findByUserId(staffUserId)
                .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Staff profile not found"));
        return bookingRepository.findByStylistIdWithDetails(profile.getId()).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listAllBookingsForAdmin() {
        return bookingRepository.findAllWithDetails().stream()
                .map(BookingResponse::from)
                .toList();
    }

    private static void validateStatusTransition(BookingStatus current, BookingStatus target) {
        boolean valid = switch (current) {
            case CONFIRMED -> target == BookingStatus.IN_PROGRESS
                    || target == BookingStatus.COMPLETED
                    || target == BookingStatus.NO_SHOW
                    || target == BookingStatus.CANCELLED;
            case IN_PROGRESS -> target == BookingStatus.COMPLETED || target == BookingStatus.NO_SHOW;
            default -> false;
        };
        if (!valid) {
            throw new BadRequestException("INVALID_STATUS_TRANSITION",
                    "Cannot transition booking from " + current + " to " + target);
        }
    }

    private SalonSettings getSalonSettings() {
        return salonSettingsRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Salon settings missing"));
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
