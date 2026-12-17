package com.salonease.booking.service;

import com.salonease.booking.dto.BookingResponse;
import com.salonease.booking.dto.ConfirmHoldBookingRequest;
import com.salonease.booking.dto.CreateBookingHoldRequest;
import com.salonease.booking.dto.HomeServiceAddressRequest;
import com.salonease.booking.entity.*;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.repository.BookingStatusHistoryRepository;
import com.salonease.exception.*;
import com.salonease.payment.entity.PaymentStatus;
import com.salonease.payment.repository.PaymentAttemptRepository;
import com.salonease.schedule.service.AvailabilityService;
import com.salonease.schedule.service.StaffDayLockService;
import com.salonease.servicecatalog.entity.SalonService;
import com.salonease.staff.entity.StaffProfile;
import com.salonease.staff.repository.StaffProfileRepository;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import com.salonease.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class BookingService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BookingRepository bookingRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final UserRepository userRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final PricingCalculationService pricingService;
    private final AvailabilityService availabilityService;
    private final StaffDayLockService staffDayLockService;

    public BookingService(BookingRepository bookingRepository,
                          BookingStatusHistoryRepository historyRepository,
                          PaymentAttemptRepository paymentAttemptRepository,
                          UserRepository userRepository,
                          StaffProfileRepository staffProfileRepository,
                          PricingCalculationService pricingService,
                          AvailabilityService availabilityService,
                          StaffDayLockService staffDayLockService) {
        this.bookingRepository = bookingRepository;
        this.historyRepository = historyRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.userRepository = userRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.pricingService = pricingService;
        this.availabilityService = availabilityService;
        this.staffDayLockService = staffDayLockService;
    }

    @Transactional
    public BookingResponse createHold(Long customerId, CreateBookingHoldRequest request) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Customer account not found"));
        if (!customer.isActive()) {
            throw new ForbiddenException("ACCOUNT_DISABLED", "Account is disabled");
        }
        if (!customer.isEmailVerified()) {
            throw new ForbiddenException("EMAIL_NOT_VERIFIED", "Please verify your email before booking");
        }

        if (request.bookingType() == BookingType.HOME_SERVICE && request.homeServiceAddress() == null) {
            throw new BadRequestException("HOME_ADDRESS_REQUIRED",
                    "Home-service address is required for home-service appointments");
        }

        PricingCalculationService.BookingCalculation calc = pricingService.calculateQuote(
                request.serviceIds(), request.bookingType(), request.serviceAreaId());

        Instant appointmentStart = request.appointmentStart();
        Instant appointmentEnd = appointmentStart.plusSeconds(calc.totalServiceDurationMinutes() * 60L);
        Instant blockStart = appointmentStart.minusSeconds(calc.travelBufferMinutes() * 60L);
        Instant blockEnd = appointmentEnd.plusSeconds((calc.totalBufferMinutes() + calc.travelBufferMinutes()) * 60L);

        SalonSettings settings = availabilityService.getSalonSettings();
        ZoneId zone = ZoneId.of(settings.getSalonTimezone());
        LocalDate salonLocalDate = ZonedDateTime.ofInstant(appointmentStart, zone).toLocalDate();

        StaffProfile assignedStylist = lockAndSelectStylist(
                request.stylistId(),
                request.serviceIds(),
                request.bookingType(),
                salonLocalDate,
                appointmentStart,
                blockStart,
                blockEnd
        );

        Instant now = Instant.now();
        Instant holdExpiresAt = now.plusSeconds(calc.holdDurationMinutes() * 60L);

        Booking booking = new Booking();
        booking.setBookingReference(generateBookingReference(salonLocalDate));
        booking.setCustomer(customer);
        booking.setStylist(assignedStylist);
        booking.setBookingType(request.bookingType());
        booking.setServiceArea(calc.serviceArea());
        booking.setAppointmentStart(appointmentStart);
        booking.setAppointmentEnd(appointmentEnd);
        booking.setEffectiveBlockStart(blockStart);
        booking.setEffectiveBlockEnd(blockEnd);
        booking.setStatus(BookingStatus.PAYMENT_REQUIRED);
        booking.setPaymentStatus(PaymentStatus.NOT_PAID);
        booking.setSubtotal(calc.subtotal());
        booking.setHomeServiceFee(calc.homeServiceFee());
        booking.setDiscountAmount(calc.discountAmount());
        booking.setTotalAmount(calc.totalAmount());
        booking.setAdvanceRequired(calc.advanceRequired());
        booking.setAdvancePaid(BigDecimal.ZERO);
        booking.setBalanceDue(calc.totalAmount());
        booking.setHoldExpiresAt(holdExpiresAt);
        booking.setNotes(trimOrNull(request.notes()));

        for (SalonService svc : calc.services()) {
            BookingServiceItem item = new BookingServiceItem();
            item.setBooking(booking);
            item.setService(svc);
            item.setServiceNameSnapshot(svc.getName());
            item.setUnitPriceSnapshot(svc.getPrice());
            item.setDurationSnapshot(svc.getDurationMinutes());
            item.setBufferSnapshot(svc.getBufferMinutes());
            item.setQuantity(1);
            item.setTotalPrice(svc.getPrice());
            booking.getServices().add(item);
        }

        if (request.bookingType() == BookingType.HOME_SERVICE && calc.serviceArea() != null) {
            HomeServiceAddressRequest addrReq = request.homeServiceAddress();
            HomeServiceAddress addr = new HomeServiceAddress();
            addr.setBooking(booking);
            addr.setServiceArea(calc.serviceArea());
            addr.setFlatHouseNo(addrReq.flatHouseNo().trim());
            addr.setStreet(addrReq.street().trim());
            addr.setArea(addrReq.area() != null && !addrReq.area().isBlank()
                    ? addrReq.area().trim() : calc.serviceArea().getAreaName());
            addr.setCity(addrReq.city() != null && !addrReq.city().isBlank()
                    ? addrReq.city().trim() : calc.serviceArea().getCity());
            addr.setPostalCode(addrReq.postalCode() != null && !addrReq.postalCode().isBlank()
                    ? addrReq.postalCode().trim() : calc.serviceArea().getPostalCode());
            addr.setLandmark(trimOrNull(addrReq.landmark()));
            addr.setContactPhone(addrReq.contactPhone().trim());
            addr.setInstructions(trimOrNull(addrReq.instructions()));
            addr.setFeeSnapshot(calc.homeServiceFee());
            addr.setTravelBufferSnapshot(calc.travelBufferMinutes());
            booking.setHomeServiceAddress(addr);
        }

        Booking saved = bookingRepository.save(booking);
        recordHistory(saved, null, BookingStatus.PAYMENT_REQUIRED, customer, "5-minute temporary slot hold created");
        return BookingResponse.from(saved);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public BookingResponse confirmHoldForPayment(Long customerId, ConfirmHoldBookingRequest request) {
        Booking booking = bookingRepository.findByIdForUpdate(request.holdId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking hold not found"));

        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new ForbiddenException("FORBIDDEN", "You do not own this booking hold");
        }

        if (booking.getStatus() == BookingStatus.EXPIRED) {
            throw new BadRequestException("HOLD_EXPIRED",
                    "Your 5-minute slot hold has expired. Please select a new time slot.");
        }

        if (booking.getStatus() != BookingStatus.PAYMENT_REQUIRED) {
            return BookingResponse.from(bookingRepository.findByIdWithDetails(booking.getId()).orElse(booking));
        }

        Instant now = Instant.now();
        if (booking.getHoldExpiresAt() != null && !booking.getHoldExpiresAt().isAfter(now)) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            recordHistory(booking, BookingStatus.PAYMENT_REQUIRED, BookingStatus.EXPIRED,
                    booking.getCustomer(), "5-minute slot hold expired before payment submission");
            throw new BadRequestException("HOLD_EXPIRED",
                    "Your 5-minute slot hold has expired. Please select a new time slot.");
        }

        if (request.notes() != null && !request.notes().isBlank()) {
            booking.setNotes(request.notes().trim());
            bookingRepository.save(booking);
        }

        Booking detailed = bookingRepository.findByIdWithDetails(booking.getId()).orElse(booking);
        return BookingResponse.from(detailed);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listCustomerBookings(Long customerId) {
        return bookingRepository.findByCustomerIdWithDetails(customerId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingForActor(Long bookingId, Long actorUserId, boolean isAdmin, boolean isStaff) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        boolean isOwner = booking.getCustomer().getId().equals(actorUserId);
        boolean isAssignedStylist = isStaff && booking.getStylist().getUser().getId().equals(actorUserId);
        if (!isOwner && !isAdmin && !isAssignedStylist) {
            throw new ForbiddenException("FORBIDDEN", "You do not have permission to view this booking");
        }
        return BookingResponse.from(booking);
    }

    @Transactional
    public void expireUnpaidHold(Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId).orElse(null);
        if (booking == null) {
            return;
        }
        // Never expire a booking once payment has been submitted or confirmed
        if (booking.getStatus() != BookingStatus.PAYMENT_REQUIRED) {
            return;
        }
        Instant now = Instant.now();
        if (booking.getHoldExpiresAt() == null || booking.getHoldExpiresAt().isAfter(now)) {
            return;
        }
        booking.setStatus(BookingStatus.EXPIRED);
        bookingRepository.save(booking);
        paymentAttemptRepository.expireCreatedAttemptsForBooking(booking.getId());
        recordHistory(booking, BookingStatus.PAYMENT_REQUIRED, BookingStatus.EXPIRED,
                null, "5-minute unpaid slot hold expired automatically");
    }

    public void recordHistory(Booking booking,
                              BookingStatus fromStatus,
                              BookingStatus toStatus,
                              User changedBy,
                              String reason) {
        BookingStatusHistory history = new BookingStatusHistory();
        history.setBooking(booking);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setChangedBy(changedBy);
        history.setReason(reason);
        historyRepository.save(history);
    }

    private StaffProfile lockAndSelectStylist(Long requestedStylistId,
                                              List<Long> serviceIds,
                                              BookingType bookingType,
                                              LocalDate salonLocalDate,
                                              Instant appointmentStart,
                                              Instant blockStart,
                                              Instant blockEnd) {
        List<StaffProfile> candidates = availabilityService.findEligibleStylists(
                serviceIds, bookingType, requestedStylistId);

        if (requestedStylistId != null) {
            StaffProfile stylist = candidates.get(0);
            staffDayLockService.acquireDayLock(stylist.getId(), salonLocalDate);
            boolean available = availabilityService.isStylistAvailableInsideLock(
                    stylist, serviceIds, bookingType, appointmentStart, blockStart, blockEnd, null);
            if (!available) {
                throw new ConflictException("SLOT_ALREADY_RESERVED",
                        "Selected time slot is unavailable or already reserved");
            }
            return stylist;
        }

        for (StaffProfile candidate : candidates) {
            staffDayLockService.acquireDayLock(candidate.getId(), salonLocalDate);
            boolean available = availabilityService.isStylistAvailableInsideLock(
                    candidate, serviceIds, bookingType, appointmentStart, blockStart, blockEnd, null);
            if (available) {
                return candidate;
            }
        }

        throw new ConflictException("NO_STYLIST_AVAILABLE",
                "No qualified stylist is available for the requested time slot");
    }

    private String generateBookingReference(LocalDate date) {
        String prefix = "SE-" + date.format(REF_DATE) + "-";
        for (int attempt = 0; attempt < 5; attempt++) {
            String suffix = String.format("%06d", RANDOM.nextInt(1_000_000));
            String candidate = prefix + suffix;
            if (bookingRepository.findByBookingReference(candidate).isEmpty()) {
                return candidate;
            }
        }
        return prefix + Long.toString(System.nanoTime(), 36).toUpperCase();
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
