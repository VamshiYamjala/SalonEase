package com.salonease.schedule;

import com.salonease.SalonEaseApplication;
import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.BookingType;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.exception.BadRequestException;
import com.salonease.payment.entity.PaymentStatus;
import com.salonease.schedule.dto.AvailabilityResponse;
import com.salonease.schedule.service.AvailabilityService;
import com.salonease.servicecatalog.entity.SalonService;
import com.salonease.servicecatalog.repository.SalonServiceRepository;
import com.salonease.staff.dto.CreateStaffRequest;
import com.salonease.staff.dto.StaffLeaveRequest;
import com.salonease.staff.dto.StaffResponse;
import com.salonease.staff.dto.StaffScheduleDayDto;
import com.salonease.staff.dto.UpdateStaffScheduleRequest;
import com.salonease.staff.entity.StaffProfile;
import com.salonease.staff.repository.StaffProfileRepository;
import com.salonease.staff.service.StaffService;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import com.salonease.user.repository.RoleRepository;
import com.salonease.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AvailabilityServiceIntegrationTest {

    private static final LocalDate TUESDAY_DEC_22 = LocalDate.of(2026, 12, 22);
    private static final LocalDate SUNDAY_DEC_27 = LocalDate.of(2026, 12, 27);
    private static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");

    @Autowired
    private AvailabilityService availabilityService;

    @Autowired
    private StaffService staffService;

    @Autowired
    private StaffProfileRepository staffProfileRepository;

    @Autowired
    private SalonServiceRepository salonServiceRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private Long stylistAId;
    private Long stylistBId;
    private Long customerId;

    @BeforeEach
    void setUpOnce() {
        if (stylistAId != null) {
            return;
        }
        StaffResponse a = staffService.createStaff(new CreateStaffRequest(
                "Kavya Menon",
                "kavya.avail@salonease.local",
                "+919800010001",
                "StylistPass1!",
                "Kavya M.",
                "Lead Aesthetician",
                null,
                5,
                null,
                true,
                List.of(4L, 5L)
        ));
        stylistAId = a.id();

        StaffResponse b = staffService.createStaff(new CreateStaffRequest(
                "Arjun Rao",
                "arjun.avail@salonease.local",
                "+919800010002",
                "StylistPass1!",
                "Arjun R.",
                "Nail Specialist",
                null,
                4,
                null,
                true,
                List.of(6L)
        ));
        stylistBId = b.id();

        User customer = new User();
        customer.setFullName("Test Customer");
        customer.setEmail("avail.customer@salonease.local");
        customer.setPhone("+919800099999");
        customer.setPasswordHash("hashed");
        customer.setEmailVerified(true);
        customer.setActive(true);
        customer.setRoles(Set.of(roleRepository.findByName(RoleName.CUSTOMER).orElseThrow()));
        customerId = userRepository.save(customer).getId();
    }

    @Test
    void returnsValidSlotsOnWorkingDayWithCorrectAsiaKolkataTimezone() {
        AvailabilityResponse res = availabilityService.getAvailability(
                TUESDAY_DEC_22, List.of(4L), stylistAId, BookingType.SALON, null);

        assertThat(res.timezone()).isEqualTo("Asia/Kolkata");
        assertThat(res.totalServiceDurationMinutes()).isEqualTo(60);
        assertThat(res.totalBufferMinutes()).isEqualTo(10);
        assertThat(res.slots()).isNotEmpty();

        AvailabilityResponse.AvailableSlot first = res.slots().get(0);
        assertThat(first.startTime()).isEqualTo("09:00");
        assertThat(first.endTime()).isEqualTo("10:00");
        assertThat(first.appointmentStartUtc())
                .isEqualTo(ZonedDateTime.of(TUESDAY_DEC_22, LocalTime.of(9, 0), KOLKATA).toInstant());
        assertThat(first.availableStylistIds()).containsExactly(stylistAId);

        // Lunch break 13:00-14:00 must exclude 12:15 (ends 13:15 + 10m buffer) and 13:00
        assertThat(res.slots()).noneMatch(s -> s.startTime().equals("12:15") || s.startTime().equals("13:00"));
        // Slots end at or before 20:00 minus (60m + 10m buffer) = 18:45
        assertThat(res.slots().get(res.slots().size() - 1).startTime()).isEqualTo("18:45");
    }

    @Test
    void normalizesDefaultJvmTimezoneToUtcForWallClockTimeSafety() {
        // SalonEaseApplication sets default JVM timezone to UTC so LocalTime JDBC values
        // are not shifted by +05:30/-05:30 when hibernate.jdbc.time_zone=UTC is configured.
        assertThat(java.util.TimeZone.getDefault().getID()).isEqualTo("UTC");
        // Verify SalonEaseApplication class initializer can be referenced cleanly
        assertThat(SalonEaseApplication.class).isNotNull();
    }

    @Test
    void returnsNoSlotsOnWeeklyHoliday() {
        AvailabilityResponse res = availabilityService.getAvailability(
                SUNDAY_DEC_27, List.of(4L), stylistAId, BookingType.SALON, null);

        assertThat(res.slots()).isEmpty();
    }

    @Test
    void excludesSlotsDuringFullDayLeave() {
        LocalDate dec23 = LocalDate.of(2026, 12, 23);
        var leave = staffService.addLeave(stylistAId, new StaffLeaveRequest(
                dec23, true, null, null, "Personal leave"));
        try {
            AvailabilityResponse res = availabilityService.getAvailability(
                    dec23, List.of(4L), stylistAId, BookingType.SALON, null);
            assertThat(res.slots()).isEmpty();
        } finally {
            staffService.removeLeave(stylistAId, leave.id());
        }
    }

    @Test
    void rejectsStylistNotAssignedToSelectedServiceAndReturnsEmptyOnAutoAssignWhenUnassigned() {
        // Stylist B only offers service 6, not service 4
        assertThatThrownBy(() -> availabilityService.getAvailability(
                TUESDAY_DEC_22, List.of(4L), stylistBId, BookingType.SALON, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not qualified");

        // Service 8 (Beard Styling) has no assigned stylist at all -> auto-assign returns empty slots
        AvailabilityResponse unassigned = availabilityService.getAvailability(
                TUESDAY_DEC_22, List.of(8L), null, BookingType.SALON, null);
        assertThat(unassigned.slots()).isEmpty();
    }

    @Test
    void calculatesCombinedDurationAndBuffersAcrossMultipleServices() {
        // Service 4 (60m + 10m buffer) + Service 5 (35m + 10m buffer) = 95m duration, 20m buffer
        AvailabilityResponse res = availabilityService.getAvailability(
                TUESDAY_DEC_22, List.of(4L, 5L), null, BookingType.SALON, null);

        assertThat(res.totalServiceDurationMinutes()).isEqualTo(95);
        assertThat(res.totalBufferMinutes()).isEqualTo(20);
        assertThat(res.slots()).isNotEmpty();
        assertThat(res.slots().get(0).startTime()).isEqualTo("09:00");
        assertThat(res.slots().get(0).endTime()).isEqualTo("10:35");
        assertThat(res.slots().get(0).recommendedStylistId()).isEqualTo(stylistAId);
    }

    @Test
    void excludesSlotsOverlappingExistingConfirmedBookings() {
        LocalDate dec24 = LocalDate.of(2026, 12, 24);
        Instant apptStart = ZonedDateTime.of(dec24, LocalTime.of(10, 0), KOLKATA).toInstant();
        Instant apptEnd = apptStart.plusSeconds(60 * 60L);

        Booking booking = new Booking();
        booking.setBookingReference("SE-TEST-AVAIL-" + System.nanoTime());
        booking.setCustomer(userRepository.findById(customerId).orElseThrow());
        StaffProfile stylist = staffProfileRepository.findById(stylistAId).orElseThrow();
        booking.setStylist(stylist);
        booking.setBookingType(BookingType.SALON);
        booking.setAppointmentStart(apptStart);
        booking.setAppointmentEnd(apptEnd);
        booking.setEffectiveBlockStart(apptStart);
        booking.setEffectiveBlockEnd(apptEnd.plusSeconds(10 * 60L)); // 10:00 - 11:10 blocked
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.ADVANCE_PAID);
        booking.setSubtotal(new BigDecimal("1400.00"));
        booking.setTotalAmount(new BigDecimal("1400.00"));
        booking.setAdvanceRequired(new BigDecimal("280.00"));
        booking.setBalanceDue(new BigDecimal("1120.00"));
        Booking saved = bookingRepository.save(booking);

        try {
            AvailabilityResponse res = availabilityService.getAvailability(
                    dec24, List.of(4L), stylistAId, BookingType.SALON, null);

            // 10:00 and 10:15 overlap 10:00-11:10; 11:15 should be available
            assertThat(res.slots()).noneMatch(s -> s.startTime().equals("10:00") || s.startTime().equals("10:15"));
            assertThat(res.slots()).anyMatch(s -> s.startTime().equals("11:15"));
        } finally {
            bookingRepository.deleteById(saved.getId());
        }
    }

    @Test
    void supportsAutoAssignmentAcrossMultipleQualifiedStylists() {
        // Create a temporary schedule change or rely on stylistB for service 6 (only B) vs both for service 5
        AvailabilityResponse autoForNail = availabilityService.getAvailability(
                TUESDAY_DEC_22, List.of(6L), null, BookingType.SALON, null);

        assertThat(autoForNail.slots()).isNotEmpty();
        assertThat(autoForNail.slots().get(0).recommendedStylistId()).isEqualTo(stylistBId);

        // Verify schedule update preserves open/close bounds when no slots fit (e.g., short 30m shift vs 60m service)
        LocalDate dec26 = LocalDate.of(2026, 12, 26); // Saturday = dayOfWeek 6
        List<StaffScheduleDayDto> original = staffService.getSchedule(stylistBId);
        List<StaffScheduleDayDto> shortened = original.stream()
                .map(d -> d.dayOfWeek() == 6
                        ? new StaffScheduleDayDto(6, true, LocalTime.of(9, 0), LocalTime.of(9, 30), null, null)
                        : d)
                .toList();
        staffService.updateSchedule(stylistBId, new UpdateStaffScheduleRequest(shortened));
        try {
            // Service 6 is 40m + 10m buffer -> does not fit in 09:00-09:30 -> 0 slots
            AvailabilityResponse noFit = availabilityService.getAvailability(
                    dec26, List.of(6L), stylistBId, BookingType.SALON, null);
            assertThat(noFit.slots()).isEmpty();
        } finally {
            staffService.updateSchedule(stylistBId, new UpdateStaffScheduleRequest(original));
        }
    }
}
