package com.salonease.booking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonease.auth.dto.LoginRequest;
import com.salonease.auth.dto.RegisterRequest;
import com.salonease.auth.dto.VerifyEmailRequest;
import com.salonease.booking.dto.CreateBookingHoldRequest;
import com.salonease.booking.dto.HomeServiceAddressRequest;
import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.BookingType;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.scheduler.BookingHoldExpiryScheduler;
import com.salonease.notification.service.EmailService;
import com.salonease.servicecatalog.dto.ServiceRequest;
import com.salonease.staff.dto.CreateStaffRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestPropertySource(properties = {
        "salonease.admin-bootstrap.name=Booking Admin",
        "salonease.admin-bootstrap.email=booking.admin@salonease.local",
        "salonease.admin-bootstrap.phone=+919999999992",
        "salonease.admin-bootstrap.password=AdminPass#2026"
})
class BookingConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingHoldExpiryScheduler holdExpiryScheduler;

    @MockBean
    private EmailService emailService;

    private String adminToken;
    private String customerAToken;
    private String customerBToken;
    private Long stylistId;

    @BeforeEach
    void setUpActors() throws Exception {
        if (adminToken != null) {
            return;
        }
        adminToken = login("booking.admin@salonease.local", "AdminPass#2026");

        // Create a dedicated stylist qualified for services 1 and 2
        MvcResult staffRes = mockMvc.perform(post("/api/admin/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStaffRequest(
                                "Rohan Verma",
                                "rohan.booking@salonease.local",
                                "+919800011122",
                                "StylistPass1!",
                                "Rohan V.",
                                "Senior Stylist",
                                "Specialist in cuts & spa",
                                6,
                                null,
                                true,
                                List.of(1L, 2L)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        stylistId = objectMapper.readTree(staffRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        customerAToken = registerVerifyAndLogin("Customer A", "cust.a@salonease.local", "+919811111111");
        customerBToken = registerVerifyAndLogin("Customer B", "cust.b@salonease.local", "+919822222222");
    }

    private String registerVerifyAndLogin(String name, String email, String phone) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(name, email, phone, "CustPass1!", "CustPass1!"))))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendOtpEmail(eq(email), anyString(), otpCaptor.capture());

        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyEmailRequest(email, otpCaptor.getValue()))))
                .andExpect(status().isOk());

        return login(email, "CustPass1!");
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private LocalDate nextWorkingDay(int daysAhead) {
        LocalDate d = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(daysAhead);
        while (d.getDayOfWeek().getValue() == 7) {
            d = d.plusDays(1);
        }
        return d;
    }

    @Test
    void preventsConcurrentDoubleBookingAndPreservesSnapshots() throws Exception {
        LocalDate bookingDate = nextWorkingDay(2);
        Instant slotStart = ZonedDateTime.of(bookingDate, java.time.LocalTime.of(10, 0),
                ZoneId.of("Asia/Kolkata")).toInstant();

        // Check availability first
        mockMvc.perform(get("/api/availability")
                        .param("date", bookingDate.toString())
                        .param("serviceIds", "1", "2")
                        .param("stylistId", String.valueOf(stylistId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalServiceDurationMinutes").value(105))
                .andExpect(jsonPath("$.data.subtotal").value(1200.0))
                .andExpect(jsonPath("$.data.advanceRequired").value(240.0));

        CreateBookingHoldRequest holdReq = new CreateBookingHoldRequest(
                List.of(1L, 2L),
                stylistId,
                BookingType.SALON,
                slotStart,
                null,
                null,
                "Simultaneous booking test"
        );
        String body = objectMapper.writeValueAsString(holdReq);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        List<Future<Integer>> results = new ArrayList<>();
        for (String token : List.of(customerAToken, customerBToken)) {
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return mockMvc.perform(post("/api/bookings/hold")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }));
        }

        ready.await();
        go.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : results) {
            statuses.add(f.get());
        }
        pool.shutdown();

        // Exactly one succeeds (201) and one gets 409 Conflict
        assertThat(statuses).containsExactlyInAnyOrder(201, 409);

        // Verify only 1 active booking overlaps that window
        List<Booking> blocking = bookingRepository.findBlockingBookings(
                stylistId, slotStart.minusSeconds(3600), slotStart.plusSeconds(10_000), Instant.now());
        assertThat(blocking).hasSize(1);
        Long winningBookingId = blocking.get(0).getId();

        // Ownership enforcement: Customer A vs Customer B
        int statusA = mockMvc.perform(get("/api/bookings/" + winningBookingId)
                        .header("Authorization", "Bearer " + customerAToken))
                .andReturn().getResponse().getStatus();
        int statusB = mockMvc.perform(get("/api/bookings/" + winningBookingId)
                        .header("Authorization", "Bearer " + customerBToken))
                .andReturn().getResponse().getStatus();
        assertThat(List.of(statusA, statusB)).containsExactlyInAnyOrder(200, 403);

        // Snapshot immutability: update service #1 price in catalog, booking snapshot stays ₹450.00
        mockMvc.perform(put("/api/admin/services/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ServiceRequest(
                                1L, "Signature Haircut & Finish", "signature-haircut",
                                "Updated price test", new BigDecimal("999.00"), 45, 10, null, true, null, true))))
                .andExpect(status().isOk());

        Booking persisted = bookingRepository.findByIdWithDetails(winningBookingId).orElseThrow();
        assertThat(persisted.getSubtotal()).isEqualByComparingTo("1200.00");
        assertThat(persisted.getServices())
                .anySatisfy(item -> {
                    assertThat(item.getService().getId()).isEqualTo(1L);
                    assertThat(item.getUnitPriceSnapshot()).isEqualByComparingTo("450.00");
                });

        // Restore seeded service #1 price so subsequent test classes see pristine seed data
        mockMvc.perform(put("/api/admin/services/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ServiceRequest(
                                1L, "Signature Haircut & Finish", "signature-haircut",
                                "Consultation, precision cut, wash, and signature blow-dry.",
                                new BigDecimal("450.00"), 45, 10, null, true, null, true))))
                .andExpect(status().isOk());
    }

    @Test
    void expiresUnpaidHoldButPreservesPaymentSubmittedAndSupportsHomeServiceAutoAssign() throws Exception {
        LocalDate bookingDate = nextWorkingDay(5);
        Instant slotStart = ZonedDateTime.of(bookingDate, java.time.LocalTime.of(15, 0),
                ZoneId.of("Asia/Kolkata")).toInstant();

        // Home-service booking with auto-assignment (stylistId = null) and service area #2 (Koramangala: ₹200, min ₹750, 30m travel)
        CreateBookingHoldRequest homeReq = new CreateBookingHoldRequest(
                List.of(2L), // Hair Spa ₹750
                null,
                BookingType.HOME_SERVICE,
                slotStart,
                2L,
                new HomeServiceAddressRequest(
                        "Flat 402", "80 Feet Road", null, null, null, "Near Sony Signal", "+919876543210", "Call on arrival"
                ),
                "Home spa test"
        );

        MvcResult holdRes = mockMvc.perform(post("/api/bookings/hold")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(homeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stylistId").value(stylistId))
                .andExpect(jsonPath("$.data.homeServiceFee").value(200.0))
                .andExpect(jsonPath("$.data.totalAmount").value(950.0))
                .andExpect(jsonPath("$.data.advanceRequired").value(190.0))
                .andReturn();

        Long holdId = objectMapper.readTree(holdRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Simulate 5-minute expiry while unpaid
        Booking hold = bookingRepository.findById(holdId).orElseThrow();
        hold.setHoldExpiresAt(Instant.now().minusSeconds(10));
        bookingRepository.save(hold);

        holdExpiryScheduler.expireUnpaidHolds();

        Booking expired = bookingRepository.findById(holdId).orElseThrow();
        assertThat(expired.getStatus()).isEqualTo(BookingStatus.EXPIRED);

        // Slot is now free again! Re-book same slot and mark PAYMENT_SUBMITTED
        MvcResult secondHoldRes = mockMvc.perform(post("/api/bookings/hold")
                        .header("Authorization", "Bearer " + customerBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(homeReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long secondId = objectMapper.readTree(secondHoldRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        Booking submitted = bookingRepository.findById(secondId).orElseThrow();
        submitted.setStatus(BookingStatus.PAYMENT_SUBMITTED);
        submitted.setHoldExpiresAt(Instant.now().minusSeconds(60));
        bookingRepository.save(submitted);

        holdExpiryScheduler.expireUnpaidHolds();

        Booking stillPreserved = bookingRepository.findById(secondId).orElseThrow();
        assertThat(stillPreserved.getStatus()).isEqualTo(BookingStatus.PAYMENT_SUBMITTED);
    }
}
