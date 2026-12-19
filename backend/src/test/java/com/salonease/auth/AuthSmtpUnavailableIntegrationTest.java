package com.salonease.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonease.auth.dto.RegisterRequest;
import com.salonease.auth.dto.ResendOtpRequest;
import com.salonease.security.RateLimitingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.mail.host=localhost",
        "spring.mail.username=",
        "spring.mail.password="
})
class AuthSmtpUnavailableIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RateLimitingService rateLimitingService;

    @BeforeEach
    void resetRateLimits() {
        rateLimitingService.clearAll();
    }

    @Test
    void reportsMeaningfulWarningOnRegisterAnd503OnResendWhenSmtpUnavailable() throws Exception {
        String email = "smtp.check." + System.nanoTime() + "@example.com";
        RegisterRequest req = new RegisterRequest(
                "Meera Iyer", email, "+919876543210", "StrongPass1!", "StrongPass1!");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.emailVerified").value(false))
                .andExpect(jsonPath("$.message", containsString("SMTP is not configured")));

        mockMvc.perform(post("/api/auth/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResendOtpRequest(email))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.errorCode").value("SMTP_UNAVAILABLE"))
                .andExpect(jsonPath("$.message", containsString("SMTP")));
    }
}
