package com.salonease.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonease.auth.dto.LoginRequest;
import com.salonease.auth.dto.RegisterRequest;
import com.salonease.auth.dto.ResendOtpRequest;
import com.salonease.auth.dto.VerifyEmailRequest;
import com.salonease.notification.service.EmailService;
import com.salonease.security.CookieUtil;
import com.salonease.security.RateLimitingService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "salonease.admin-bootstrap.name=Bootstrap Admin",
        "salonease.admin-bootstrap.email=admin.bootstrap@salonease.local",
        "salonease.admin-bootstrap.phone=+919999999999",
        "salonease.admin-bootstrap.password=AdminPass#2026"
})
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RateLimitingService rateLimitingService;

    @MockBean
    private EmailService emailService;

    @BeforeEach
    void resetRateLimits() {
        rateLimitingService.clearAll();
    }

    @Test
    void fullRegistrationOtpVerificationLoginRefreshReuseAndLogoutFlow() throws Exception {
        RegisterRequest mismatch = new RegisterRequest(
                "Priya Nair", "priya@example.com", "+919876543210", "StrongPass1!", "Mismatch1!");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatch)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.errorCode").value("PASSWORD_MISMATCH"));

        RegisterRequest valid = new RegisterRequest(
                "Priya Nair", "priya@example.com", "+919876543210", "StrongPass1!", "StrongPass1!");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("priya@example.com"))
                .andExpect(jsonPath("$.data.emailVerified").value(false))
                .andExpect(jsonPath("$.data.roles[0]").value("CUSTOMER"));

        // Duplicate registration blocked
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isConflict());

        // Login before verification blocked
        LoginRequest loginReq = new LoginRequest("priya@example.com", "StrongPass1!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.errorCode").value("EMAIL_NOT_VERIFIED"));

        // Resend OTP and capture OTP
        mockMvc.perform(post("/api/auth/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResendOtpRequest("priya@example.com"))))
                .andExpect(status().isOk());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendOtpEmail(eq("priya@example.com"), anyString(), otpCaptor.capture());
        String latestOtp = otpCaptor.getValue();

        // Wrong OTP rejected
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyEmailRequest("priya@example.com", "000000"))))
                .andExpect(status().isBadRequest());

        // Valid OTP verifies account
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyEmailRequest("priya@example.com", latestOtp))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailVerified").value(true));

        // Login succeeds with JWT and HttpOnly refresh cookie
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginJson.path("data").path("accessToken").asText();
        Cookie refreshCookie = loginResult.getResponse().getCookie(CookieUtil.REFRESH_COOKIE_NAME);
        assertThat(refreshCookie).isNotNull();
        assertThat(refreshCookie.isHttpOnly()).isTrue();

        // Unauthenticated /me rejected
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // Authenticated /me succeeds
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("priya@example.com"));

        // Customer blocked from /api/admin/**
        mockMvc.perform(get("/api/admin/any")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());

        // Refresh rotates token
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie(CookieUtil.REFRESH_COOKIE_NAME);
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(refreshCookie.getValue());

        // Reusing revoked original refresh token triggers reuse detection and invalidates family
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.data.errorCode").value("TOKEN_REUSE_DETECTED"));

        // Rotated token is now also revoked because reuse invalidated all user sessions
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized());

        // Logout clears cookie
        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout")
                        .cookie(rotatedCookie))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cleared = logoutResult.getResponse().getCookie(CookieUtil.REFRESH_COOKIE_NAME);
        assertThat(cleared).isNotNull();
        assertThat(cleared.getMaxAge()).isZero();
    }

    @Test
    void adminBootstrapAndLoginRateLimitWork() throws Exception {
        // Bootstrapped admin can sign in immediately without public registration
        LoginRequest adminLogin = new LoginRequest("admin.bootstrap@salonease.local", "AdminPass#2026");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles[0]").value("ADMIN"));

        // Rate limit triggers after 8 bad attempts for same email
        LoginRequest bad = new LoginRequest("ratelimit@example.com", "WrongPass123");
        for (int i = 0; i < 8; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(bad)))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isTooManyRequests());
    }
}
