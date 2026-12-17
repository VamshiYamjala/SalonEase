package com.salonease.schedule.service;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingType;
import com.salonease.booking.entity.SalonSettings;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.repository.SalonSettingsRepository;
import com.salonease.booking.service.PricingCalculationService;
import com.salonease.exception.BadRequestException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.schedule.dto.AvailabilityResponse;
import com.salonease.servicecatalog.entity.SalonService;
import com.salonease.staff.entity.StaffLeave;
import com.salonease.staff.entity.StaffProfile;
import com.salonease.staff.entity.StaffSchedule;
import com.salonease.staff.repository.StaffLeaveRepository;
import com.salonease.staff.repository.StaffProfileRepository;
import com.salonease.staff.repository.StaffScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AvailabilityService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final PricingCalculationService pricingService;
    private final SalonSettingsRepository salonSettingsRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final StaffScheduleRepository staffScheduleRepository;
    private final StaffLeaveRepository staffLeaveRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityService(PricingCalculationService pricingService,
                               SalonSettingsRepository salonSettingsRepository,
                               StaffProfileRepository staffProfileRepository,
                               StaffScheduleRepository staffScheduleRepository,
                               StaffLeaveRepository staffLeaveRepository,
                               BookingRepository bookingRepository) {
        this.pricingService = pricingService;
        this.salonSettingsRepository = salonSettingsRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.staffScheduleRepository = staffScheduleRepository;
        this.staffLeaveRepository = staffLeaveRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(LocalDate date,
                                                List<Long> serviceIds,
                                                Long stylistId,
                                                BookingType bookingType,
                                                Long serviceAreaId) {
        SalonSettings settings = getSalonSettings();
        ZoneId zone = ZoneId.of(settings.getSalonTimezone());
        if (date.isBefore(LocalDate.now(zone))) {
            throw new BadRequestException("INVALID_DATE", "Cannot check availability for a past date");
        }

        PricingCalculationService.BookingCalculation calc =
                pricingService.calculateQuote(serviceIds, bookingType, serviceAreaId);

        List<StaffProfile> eligibleStylists = findEligibleStylists(serviceIds, bookingType, stylistId);
        if (eligibleStylists.isEmpty()) {
            return new AvailabilityResponse(
                    date, zone.getId(),
                    calc.totalServiceDurationMinutes(),
                    calc.totalBufferMinutes(),
                    calc.travelBufferMinutes(),
                    calc.subtotal(),
                    calc.homeServiceFee(),
                    calc.totalAmount(),
                    calc.advanceRequired(),
                    calc.balanceDue(),
                    List.of()
            );
        }

        byte dayOfWeek = (byte) date.getDayOfWeek().getValue();
        Instant dayStartUtc = date.atStartOfDay(zone).toInstant();
        Instant dayEndUtc = date.plusDays(1).atStartOfDay(zone).toInstant();
        Instant now = Instant.now();
        int stepMinutes = Math.max(5, settings.getSlotIntervalMinutes());

        Map<Long, StaffSchedule> scheduleMap = new HashMap<>();
        Map<Long, List<StaffLeave>> leaveMap = new HashMap<>();
        Map<Long, List<Booking>> bookingMap = new HashMap<>();

        for (StaffProfile sp : eligibleStylists) {
            staffScheduleRepository.findByStaffIdAndDayOfWeek(sp.getId(), dayOfWeek)
                    .ifPresent(s -> scheduleMap.put(sp.getId(), s));
            leaveMap.put(sp.getId(), staffLeaveRepository.findAllByStaffIdAndLeaveDate(sp.getId(), date));
            bookingMap.put(sp.getId(), bookingRepository.findBlockingBookings(sp.getId(), dayStartUtc, dayEndUtc, now));
        }

        List<AvailabilityResponse.AvailableSlot> slots = new ArrayList<>();
        LocalTime cursor = settings.getOpeningTime();
        LocalTime closing = settings.getClosingTime();

        while (!cursor.plusMinutes(calc.totalServiceDurationMinutes()).isAfter(closing)) {
            ZonedDateTime startZdt = ZonedDateTime.of(date, cursor, zone);
            Instant apptStart = startZdt.toInstant();
            if (apptStart.isAfter(now)) {
                Instant apptEnd = apptStart.plusSeconds(calc.totalServiceDurationMinutes() * 60L);
                Instant blockStart = apptStart.minusSeconds(calc.travelBufferMinutes() * 60L);
                Instant blockEnd = apptEnd.plusSeconds((calc.totalBufferMinutes() + calc.travelBufferMinutes()) * 60L);

                List<Long> availableIds = new ArrayList<>();
                for (StaffProfile sp : eligibleStylists) {
                    StaffSchedule schedule = scheduleMap.get(sp.getId());
                    List<StaffLeave> leaves = leaveMap.getOrDefault(sp.getId(), List.of());
                    List<Booking> existing = bookingMap.getOrDefault(sp.getId(), List.of());
                    if (isWindowFree(schedule, leaves, existing, date, zone, blockStart, blockEnd, null)) {
                        availableIds.add(sp.getId());
                    }
                }

                if (!availableIds.isEmpty()) {
                    slots.add(new AvailabilityResponse.AvailableSlot(
                            cursor.format(HH_MM),
                            startZdt.plusMinutes(calc.totalServiceDurationMinutes()).toLocalTime().format(HH_MM),
                            apptStart,
                            apptEnd,
                            availableIds,
                            availableIds.get(0)
                    ));
                }
            }
            cursor = cursor.plusMinutes(stepMinutes);
        }

        return new AvailabilityResponse(
                date,
                zone.getId(),
                calc.totalServiceDurationMinutes(),
                calc.totalBufferMinutes(),
                calc.travelBufferMinutes(),
                calc.subtotal(),
                calc.homeServiceFee(),
                calc.totalAmount(),
                calc.advanceRequired(),
                calc.balanceDue(),
                slots
        );
    }

    /**
     * Authoritative in-transaction availability check invoked AFTER acquiring staff_day_lock.
     */
    public boolean isStylistAvailableInsideLock(StaffProfile stylist,
                                                List<Long> requiredServiceIds,
                                                BookingType bookingType,
                                                Instant appointmentStart,
                                                Instant blockStart,
                                                Instant blockEnd,
                                                Long excludeBookingId) {
        if (!stylist.isActive()) {
            return false;
        }
        if (bookingType == BookingType.HOME_SERVICE && !stylist.isHomeServiceEnabled()) {
            return false;
        }
        Set<Long> offeredIds = stylist.getServices().stream()
                .filter(SalonService::isActive)
                .map(SalonService::getId)
                .collect(Collectors.toSet());
        if (!offeredIds.containsAll(requiredServiceIds)) {
            return false;
        }

        SalonSettings settings = getSalonSettings();
        ZoneId zone = ZoneId.of(settings.getSalonTimezone());
        Instant now = Instant.now();
        if (!appointmentStart.isAfter(now)) {
            return false;
        }

        LocalDate salonDate = ZonedDateTime.ofInstant(appointmentStart, zone).toLocalDate();
        byte dayOfWeek = (byte) salonDate.getDayOfWeek().getValue();
        StaffSchedule schedule = staffScheduleRepository.findByStaffIdAndDayOfWeek(stylist.getId(), dayOfWeek)
                .orElse(null);
        List<StaffLeave> leaves = staffLeaveRepository.findAllByStaffIdAndLeaveDate(stylist.getId(), salonDate);

        if (!isWindowFree(schedule, leaves, List.of(), salonDate, zone, blockStart, blockEnd, excludeBookingId)) {
            return false;
        }

        return !bookingRepository.existsOverlappingBooking(
                stylist.getId(), excludeBookingId, blockStart, blockEnd, now);
    }

    public List<StaffProfile> findEligibleStylists(List<Long> serviceIds,
                                                   BookingType bookingType,
                                                   Long requestedStylistId) {
        Set<Long> required = new HashSet<>(serviceIds);
        if (requestedStylistId != null) {
            StaffProfile stylist = staffProfileRepository.findByIdWithDetails(requestedStylistId)
                    .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Selected stylist not found"));
            if (!stylist.isActive()) {
                throw new BadRequestException("STYLIST_UNAVAILABLE", "Selected stylist is currently inactive");
            }
            if (bookingType == BookingType.HOME_SERVICE && !stylist.isHomeServiceEnabled()) {
                throw new BadRequestException("STYLIST_UNAVAILABLE",
                        "Selected stylist does not offer home-service appointments");
            }
            Set<Long> offered = stylist.getServices().stream()
                    .filter(SalonService::isActive)
                    .map(SalonService::getId)
                    .collect(Collectors.toSet());
            if (!offered.containsAll(required)) {
                throw new BadRequestException("STYLIST_NOT_QUALIFIED",
                        "Selected stylist is not qualified for all requested services");
            }
            return List.of(stylist);
        }

        return staffProfileRepository.findAllWithDetails(true, bookingType == BookingType.HOME_SERVICE)
                .stream()
                .filter(sp -> {
                    Set<Long> offered = sp.getServices().stream()
                            .filter(SalonService::isActive)
                            .map(SalonService::getId)
                            .collect(Collectors.toSet());
                    return offered.containsAll(required);
                })
                .sorted(Comparator.comparing(StaffProfile::getId))
                .toList();
    }

    public SalonSettings getSalonSettings() {
        return salonSettingsRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Salon settings missing"));
    }

    private boolean isWindowFree(StaffSchedule schedule,
                                 List<StaffLeave> leaves,
                                 List<Booking> existingBookings,
                                 LocalDate date,
                                 ZoneId zone,
                                 Instant blockStart,
                                 Instant blockEnd,
                                 Long excludeBookingId) {
        if (schedule == null || !schedule.isWorkingDay()
                || schedule.getStartTime() == null || schedule.getEndTime() == null) {
            return false;
        }

        Instant workStart = ZonedDateTime.of(date, schedule.getStartTime(), zone).toInstant();
        Instant workEnd = ZonedDateTime.of(date, schedule.getEndTime(), zone).toInstant();
        if (blockStart.isBefore(workStart) || blockEnd.isAfter(workEnd)) {
            return false;
        }

        if (schedule.getBreakStart() != null && schedule.getBreakEnd() != null) {
            Instant breakStart = ZonedDateTime.of(date, schedule.getBreakStart(), zone).toInstant();
            Instant breakEnd = ZonedDateTime.of(date, schedule.getBreakEnd(), zone).toInstant();
            if (overlaps(blockStart, blockEnd, breakStart, breakEnd)) {
                return false;
            }
        }

        for (StaffLeave leave : leaves) {
            if (leave.isFullDay()) {
                return false;
            }
            if (leave.getStartTime() != null && leave.getEndTime() != null) {
                Instant leaveStart = ZonedDateTime.of(date, leave.getStartTime(), zone).toInstant();
                Instant leaveEnd = ZonedDateTime.of(date, leave.getEndTime(), zone).toInstant();
                if (overlaps(blockStart, blockEnd, leaveStart, leaveEnd)) {
                    return false;
                }
            }
        }

        for (Booking b : existingBookings) {
            if (excludeBookingId != null && b.getId().equals(excludeBookingId)) {
                continue;
            }
            if (overlaps(blockStart, blockEnd, b.getEffectiveBlockStart(), b.getEffectiveBlockEnd())) {
                return false;
            }
        }

        return true;
    }

    private static boolean overlaps(Instant startA, Instant endA, Instant startB, Instant endB) {
        return startA.isBefore(endB) && endA.isAfter(startB);
    }
}
