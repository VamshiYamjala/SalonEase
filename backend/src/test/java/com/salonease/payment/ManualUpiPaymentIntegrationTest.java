package com.salonease.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonease.auth.dto.LoginRequest;
import com.salonease.auth.dto.RegisterRequest;
import com.salonease.auth.dto.VerifyEmailRequest;
import com.salonease.booking.dto.CreateBookingHoldRequest;
import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.BookingType;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.scheduler.BookingHoldExpiryScheduler;
import com.salonease.notification.service.EmailService;
import com.salonease.payment.dto.ApprovePaymentRequest;
import com.salonease.payment.dto.GenerateQrRequest;
import com.salonease.payment.dto.RejectPaymentRequest;
import com.salonease.payment.entity.PaymentStatus;
import com.salonease.payment.repository.PaymentRepository;
import com.salonease.payment.repository.PaymentVerificationRepository;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestPropertySource(properties = {
        "salonease.admin-bootstrap.name=Payment Admin",
        "salonease.admin-bootstrap.email=payment.admin@salonease.local",
        "salonease.admin-bootstrap.phone=+919999999993",
        "salonease.admin-bootstrap.password=AdminPass#2026",
        "salonease.file-upload-location=./target/test-uploads"
})
class ManualUpiPaymentIntegrationTest {

    private static final byte[] VALID_PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentVerificationRepository verificationRepository;

    @Autowired
    private BookingHoldExpiryScheduler holdExpiryScheduler;

    @MockBean
    private EmailService emailService;

    private String adminToken;
    private String customerAToken;
    private String customerBToken;
    private Long stylistId;

    @BeforeEach
    void setUp() throws Exception {
        if (adminToken != null) {
            return;
        }
        adminToken = login("payment.admin@salonease.local", "AdminPass#2026");

        MvcResult staffRes = mockMvc.perform(post("/api/admin/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStaffRequest(
                                "Ananya Rao",
                                "ananya.pay@salonease.local",
                                "+919877766655",
                                "StylistPass1!",
                                "Ananya R.",
                                "Master Stylist",
                                "Hair & facial specialist",
                                9,
                                null,
                                true,
                                List.of(1L, 2L)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        stylistId = objectMapper.readTree(staffRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        customerAToken = registerVerifyAndLogin("Customer One", "pay.cust1@salonease.local", "+919811122233");
        customerBToken = registerVerifyAndLogin("Customer Two", "pay.cust2@salonease.local", "+919811122244");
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

    private long createHold(String token, LocalDate date, int hour) throws Exception {
        Instant start = ZonedDateTime.of(date, LocalTime.of(hour, 0), ZoneId.of("Asia/Kolkata")).toInstant();
        MvcResult res = mockMvc.perform(post("/api/bookings/hold")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateBookingHoldRequest(
                                List.of(1L, 2L), stylistId, BookingType.SALON, start, null, null, null))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("id").asLong();
    }

    @Test
    void fullManualUpiWorkflowWithDuplicateUtrRejectionAndConcurrentIdempotentApproval() throws Exception {
        LocalDate date = nextWorkingDay(2);
        long bookingAId = createHold(customerAToken, date, 10);
        long bookingBId = createHold(customerBToken, date, 15);

        // Customer A generates unique UPI QR
        MvcResult qrResA = mockMvc.perform(post("/api/payments/qr")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateQrRequest(bookingAId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.expectedAmount").value(240.0))
                .andExpect(jsonPath("$.data.qrCodeDataUrl").value(org.hamcrest.Matchers.startsWith("data:image/png;base64,")))
                .andReturn();
        long attemptAId = objectMapper.readTree(qrResA.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Reject spoofed non-image file claiming to be PNG
        MockMultipartFile spoofedFile = new MockMultipartFile(
                "evidence", "fake.png", "image/png", "not-a-real-png-header".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/payments/" + attemptAId + "/submit")
                        .file(spoofedFile)
                        .param("transactionReference", "UTR426198765432")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.errorCode").value("INVALID_FILE_UPLOAD"));

        // Submit valid PNG screenshot + UTR
        MockMultipartFile validPng = new MockMultipartFile(
                "evidence", "receipt.png", "image/png", VALID_PNG_BYTES);
        mockMvc.perform(multipart("/api/payments/" + attemptAId + "/submit")
                        .file(validPng)
                        .param("transactionReference", "UTR426198765432")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.data.bookingStatus").value("PAYMENT_SUBMITTED"))
                .andExpect(jsonPath("$.data.hasEvidence").value(true));

        // Ensure unpaid hold expiry scheduler preserves PAYMENT_SUBMITTED even if hold timestamp passed
        Booking submittedBooking = bookingRepository.findById(bookingAId).orElseThrow();
        submittedBooking.setHoldExpiresAt(Instant.now().minusSeconds(120));
        bookingRepository.save(submittedBooking);
        holdExpiryScheduler.expireUnpaidHolds();
        assertThat(bookingRepository.findById(bookingAId).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.PAYMENT_SUBMITTED);

        // Customer B generates QR and attempts to reuse Customer A's UTR -> 409 Conflict
        MvcResult qrResB = mockMvc.perform(post("/api/payments/qr")
                        .header("Authorization", "Bearer " + customerBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateQrRequest(bookingBId))))
                .andExpect(status().isCreated())
                .andReturn();
        long attemptBId = objectMapper.readTree(qrResB.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(multipart("/api/payments/" + attemptBId + "/submit")
                        .param("transactionReference", "utr 4261 9876 5432")
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.errorCode").value("DUPLICATE_TRANSACTION_REFERENCE"));

        // Customer cannot approve payments -> 403
        String approveBody = objectMapper.writeValueAsString(
                new ApprovePaymentRequest(new BigDecimal("240.00"), "Verified in statement"));
        mockMvc.perform(post("/api/admin/payments/" + attemptAId + "/approve")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(approveBody))
                .andExpect(status().isForbidden());

        // Admin views pending queue and evidence
        mockMvc.perform(get("/api/admin/payments/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].transactionReference").value("UTR426198765432"));

        mockMvc.perform(get("/api/admin/payments/" + attemptAId + "/evidence")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Concurrent/duplicate admin approval requests -> both return 200, only ONE payment & ONE confirmation email
        clearInvocations(emailService);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> approveStatuses = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            approveStatuses.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return mockMvc.perform(post("/api/admin/payments/" + attemptAId + "/approve")
                                .header("Authorization", "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(approveBody))
                        .andReturn().getResponse().getStatus();
            }));
        }
        ready.await();
        go.countDown();
        for (Future<Integer> f : approveStatuses) {
            assertThat(f.get()).isEqualTo(200);
        }
        pool.shutdown();

        Booking confirmed = bookingRepository.findById(bookingAId).orElseThrow();
        assertThat(confirmed.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(confirmed.getPaymentStatus()).isEqualTo(PaymentStatus.ADVANCE_PAID);
        assertThat(confirmed.getAdvancePaid()).isEqualByComparingTo("240.00");
        assertThat(confirmed.getBalanceDue()).isEqualByComparingTo("960.00");
        assertThat(paymentRepository.findAllByBookingIdOrderByReceivedAtAsc(bookingAId)).hasSize(1);
        assertThat(verificationRepository.findByPaymentAttemptId(attemptAId)).isPresent();
        verify(emailService, times(1)).sendNotificationSafe(
                eq("pay.cust1@salonease.local"), anyString(), eq("BOOKING_CONFIRMED"),
                anyString(), eq(bookingAId), eq(attemptAId), eq("BOOKING_CONFIRMED_" + bookingAId));
    }

    @Test
    void adminRejectionRecordsReasonAndAllowsRetryWithFreshAttemptReference() throws Exception {
        LocalDate date = nextWorkingDay(5);
        long bookingId = createHold(customerAToken, date, 10);

        MvcResult qr1 = mockMvc.perform(post("/api/payments/qr")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateQrRequest(bookingId))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode qr1Json = objectMapper.readTree(qr1.getResponse().getContentAsString()).path("data");
        long attempt1Id = qr1Json.path("id").asLong();
        String ref1 = qr1Json.path("attemptReference").asText();

        mockMvc.perform(multipart("/api/payments/" + attempt1Id + "/submit")
                        .param("transactionReference", "UTR998877665544")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/payments/" + attempt1Id + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RejectPaymentRequest("Transaction not found", "Not reflected in statement"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attemptStatus").value("REJECTED"))
                .andExpect(jsonPath("$.data.bookingStatus").value("PAYMENT_REQUIRED"))
                .andExpect(jsonPath("$.data.verification.rejectionReason").value("Transaction not found"));

        // Customer retries -> gets a brand new unique attemptReference
        MvcResult qr2 = mockMvc.perform(post("/api/payments/qr")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateQrRequest(bookingId))))
                .andExpect(status().isCreated())
                .andReturn();
        String ref2 = objectMapper.readTree(qr2.getResponse().getContentAsString())
                .path("data").path("attemptReference").asText();
        assertThat(ref2).isNotEqualTo(ref1);
    }
}
