package com.salonease.booking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonease.auth.dto.LoginRequest;
import com.salonease.auth.dto.RegisterRequest;
import com.salonease.auth.dto.VerifyEmailRequest;
import com.salonease.booking.dto.*;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.BookingType;
import com.salonease.notification.service.EmailService;
import com.salonease.payment.dto.ApprovePaymentRequest;
import com.salonease.payment.dto.GenerateQrRequest;
import com.salonease.payment.dto.RecordBalancePaymentRequest;
import com.salonease.payment.entity.PaymentMethod;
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
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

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
        "salonease.admin-bootstrap.name=Lifecycle Admin",
        "salonease.admin-bootstrap.email=lifecycle.admin@salonease.local",
        "salonease.admin-bootstrap.phone=+919999999994",
        "salonease.admin-bootstrap.password=AdminPass#2026"
})
class EndToEndLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    private String adminToken;
    private String staffAToken;
    private String staffBToken;
    private String customerToken;
    private Long staffAId;

    @BeforeEach
    void setUp() throws Exception {
        if (adminToken != null) {
            return;
        }
        adminToken = login("lifecycle.admin@salonease.local", "AdminPass#2026");

        staffAId = createStaff("Kavya Nair", "kavya.life@salonease.local", "+919800022211", "StylistPass1!", "Kavya N.");
        createStaff("Arjun Das", "arjun.life@salonease.local", "+919800022212", "StylistPass1!", "Arjun D.");
        staffAToken = login("kavya.life@salonease.local", "StylistPass1!");
        staffBToken = login("arjun.life@salonease.local", "StylistPass1!");

        customerToken = registerVerifyAndLogin("Diya Sen", "diya.life@salonease.local", "+919833344455");
    }

    private long createStaff(String name, String email, String phone, String pw, String display) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/admin/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStaffRequest(
                                name, email, phone, pw, display, "Stylist", "Bio", 5, null, true, List.of(1L, 2L)))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("id").asLong();
    }

    private String registerVerifyAndLogin(String name, String email, String phone) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(name, email, phone, "CustPass1!", "CustPass1!"))))
                .andExpect(status().isCreated());
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendOtpEmail(eq(email), anyString(), otp.capture());
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyEmailRequest(email, otp.getValue()))))
                .andExpect(status().isOk());
        return login(email, "CustPass1!");
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    private LocalDate nextWorkingDay(int daysAhead) {
        LocalDate d = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(daysAhead);
        while (d.getDayOfWeek().getValue() == 7) {
            d = d.plusDays(1);
        }
        return d;
    }

    private long createConfirmedBooking(LocalDate date, int hour, String utr) throws Exception {
        Instant start = ZonedDateTime.of(date, LocalTime.of(hour, 0), ZoneId.of("Asia/Kolkata")).toInstant();
        MvcResult hold = mockMvc.perform(post("/api/bookings/hold")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateBookingHoldRequest(
                                List.of(1L, 2L), staffAId, BookingType.SALON, start, null, null, null))))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId = objectMapper.readTree(hold.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult qr = mockMvc.perform(post("/api/payments/qr")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateQrRequest(bookingId))))
                .andExpect(status().isCreated())
                .andReturn();
        long attemptId = objectMapper.readTree(qr.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(multipart("/api/payments/" + attemptId + "/submit")
                        .param("transactionReference", utr)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/payments/" + attemptId + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ApprovePaymentRequest(new BigDecimal("240.00"), "Verified"))))
                .andExpect(status().isOk());
        return bookingId;
    }

    @Test
    void staffLifecycleBalanceReceiptReviewAndAdminReports() throws Exception {
        LocalDate date = nextWorkingDay(3);
        long bookingId = createConfirmedBooking(date, 10, "UTRLIFE10000001");

        // Staff A sees assigned booking; Staff B cannot access it
        mockMvc.perform(get("/api/staff-portal/appointments")
                        .header("Authorization", "Bearer " + staffAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(bookingId));

        mockMvc.perform(get("/api/staff-portal/appointments/" + bookingId)
                        .header("Authorization", "Bearer " + staffBToken))
                .andExpect(status().isForbidden());

        // Review before completion rejected
        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingId", bookingId, "rating", 5, "comment", "Great!"))))
                .andExpect(status().isBadRequest());

        // Staff A marks IN_PROGRESS -> COMPLETED
        mockMvc.perform(put("/api/staff-portal/appointments/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + staffAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateBookingStatusRequest(BookingStatus.IN_PROGRESS, "Started"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/staff-portal/appointments/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + staffAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateBookingStatusRequest(BookingStatus.COMPLETED, "Done"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // Staff A records remaining ₹960.00 balance
        MvcResult balRes = mockMvc.perform(post("/api/payments/balance")
                        .header("Authorization", "Bearer " + staffAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordBalancePaymentRequest(
                                bookingId, new BigDecimal("960.00"), PaymentMethod.CARD, "CARD-9911", "Settled at desk"))))
                .andExpect(status().isCreated())
                .andReturn();
        long balPaymentId = objectMapper.readTree(balRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Duplicate balance payment rejected
        mockMvc.perform(post("/api/payments/balance")
                        .header("Authorization", "Bearer " + staffAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordBalancePaymentRequest(
                                bookingId, new BigDecimal("10.00"), PaymentMethod.CASH, null, null))))
                .andExpect(status().isConflict());

        // Customer views receipt
        mockMvc.perform(get("/api/payments/receipt/" + balPaymentId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingPaymentStatus").value("FULLY_PAID"))
                .andExpect(jsonPath("$.data.paymentAmount").value(960.0));

        // Customer submits review after completion
        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingId", bookingId, "rating", 5, "comment", "Wonderful styling!"))))
                .andExpect(status().isCreated());

        // Reports reflect real DB figures
        mockMvc.perform(get("/api/admin/reports/revenue")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRevenue").value(1200.0))
                .andExpect(jsonPath("$.data.advanceCollections").value(240.0))
                .andExpect(jsonPath("$.data.balanceCollections").value(960.0));

        mockMvc.perform(get("/api/admin/reports/bookings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedAppointments").value(1));
    }

    @Test
    void rescheduleAndCancellationRefundWorkflow() throws Exception {
        LocalDate date = nextWorkingDay(6);
        long bookingId = createConfirmedBooking(date, 10, "UTRLIFE20000002");

        // Reschedule to 15:00 same day
        Instant newStart = ZonedDateTime.of(date, LocalTime.of(15, 0), ZoneId.of("Asia/Kolkata")).toInstant();
        mockMvc.perform(post("/api/bookings/" + bookingId + "/reschedule")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RescheduleBookingRequest(newStart, null, "Need afternoon slot"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rescheduleCount").value(1));

        // Cancel > 6 hours before -> refund eligible (₹240.00 REFUND_PENDING)
        MvcResult cancelRes = mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CancelBookingRequest("Travel plans changed"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.policyRefundEligible").value(true))
                .andExpect(jsonPath("$.data.calculatedRefundAmount").value(240.0))
                .andExpect(jsonPath("$.data.refundStatus").value("PENDING"))
                .andReturn();
        long cancellationId = objectMapper.readTree(cancelRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Admin manually confirms refund payout
        mockMvc.perform(post("/api/admin/cancellations/" + cancellationId + "/refund")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ProcessRefundRequest(true, "UPI-REF-778899", "UPI", "Refunded to customer UPI"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refundStatus").value("PROCESSED"));
    }
}
