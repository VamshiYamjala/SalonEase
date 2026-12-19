package com.salonease.auth.controller;

import com.salonease.auth.dto.*;
import com.salonease.auth.service.AuthService;
import com.salonease.common.ApiResponse;
import com.salonease.notification.entity.NotificationStatus;
import com.salonease.security.CookieUtil;
import com.salonease.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CookieUtil cookieUtil;

    public AuthController(AuthService authService, CookieUtil cookieUtil) {
        this.authService = authService;
        this.cookieUtil = cookieUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {
        AuthService.RegisterResult result = authService.register(request, extractClientIp(httpRequest));
        String message = switch (result.otpDeliveryStatus()) {
            case SKIPPED_NO_SMTP -> "Account created, but the verification email could not be sent because SMTP is not configured on the server. Please configure valid SMTP credentials and click Resend OTP.";
            case FAILED -> "Account created, but sending the verification email failed (SMTP authentication or connection error). Please check server SMTP credentials and click Resend OTP.";
            default -> "Registration successful. Please check your email for the 6-digit verification code.";
        };
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(message, result.user()));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest httpRequest) {
        UserSummaryResponse user = authService.verifyEmail(request, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Email verified successfully. You can now sign in.", user));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<Void>> resendOtp(
            @Valid @RequestBody ResendOtpRequest request,
            HttpServletRequest httpRequest) {
        authService.resendOtp(request, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok(
                "If an unverified account exists for this email, a new verification code has been sent.", null));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        AuthService.SessionResult session = authService.login(
                request,
                extractClientIp(httpRequest),
                httpRequest.getHeader("User-Agent")
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, session.refreshCookie().toString())
                .body(ApiResponse.ok("Signed in successfully", session.response()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(HttpServletRequest httpRequest) {
        String rawRefreshToken = cookieUtil.extractRefreshToken(httpRequest).orElse(null);
        AuthService.SessionResult session = authService.refresh(
                rawRefreshToken,
                extractClientIp(httpRequest),
                httpRequest.getHeader("User-Agent")
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, session.refreshCookie().toString())
                .body(ApiResponse.ok("Session refreshed", session.response()));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest httpRequest) {
        String rawRefreshToken = cookieUtil.extractRefreshToken(httpRequest).orElse(null);
        ResponseCookie clearedCookie = authService.logout(rawRefreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .body(ApiResponse.ok("Logged out successfully", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        UserSummaryResponse user = authService.getCurrentUser(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(user));
    }

    private static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
