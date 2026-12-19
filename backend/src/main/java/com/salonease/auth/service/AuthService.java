package com.salonease.auth.service;

import com.salonease.auth.dto.*;
import com.salonease.auth.entity.EmailOtp;
import com.salonease.auth.entity.OtpPurpose;
import com.salonease.auth.entity.RefreshToken;
import com.salonease.auth.repository.EmailOtpRepository;
import com.salonease.auth.repository.RefreshTokenRepository;
import com.salonease.exception.*;
import com.salonease.notification.entity.NotificationStatus;
import com.salonease.notification.service.EmailService;
import com.salonease.security.CookieUtil;
import com.salonease.security.JwtService;
import com.salonease.security.RateLimitingService;
import com.salonease.security.UserPrincipal;
import com.salonease.user.entity.Role;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import com.salonease.user.repository.RoleRepository;
import com.salonease.user.repository.UserRepository;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration OTP_TTL = Duration.ofMinutes(10);
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmailOtpRepository emailOtpRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CookieUtil cookieUtil;
    private final RateLimitingService rateLimitingService;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       EmailOtpRepository emailOtpRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       CookieUtil cookieUtil,
                       RateLimitingService rateLimitingService,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.emailOtpRepository = emailOtpRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.cookieUtil = cookieUtil;
        this.rateLimitingService = rateLimitingService;
        this.emailService = emailService;
    }

    public record SessionResult(AuthResponse response, ResponseCookie refreshCookie) {
    }

    public record RegisterResult(UserSummaryResponse user, NotificationStatus otpDeliveryStatus) {
    }

    @Transactional
    public RegisterResult register(RegisterRequest request, String clientIp) {
        rateLimitingService.checkAllowed("register", clientIp, 10, Duration.ofMinutes(15));

        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "Passwords do not match");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "An account with this email already exists");
        }

        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role not initialized"));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEmailVerified(false);
        user.setActive(true);
        user.setRoles(Set.of(customerRole));

        User savedUser = userRepository.save(user);
        NotificationStatus deliveryStatus = issueAndSendOtp(savedUser);
        return new RegisterResult(UserSummaryResponse.from(savedUser), deliveryStatus);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public UserSummaryResponse verifyEmail(VerifyEmailRequest request, String clientIp) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimitingService.checkAllowed("verify-otp", normalizedEmail + "|" + clientIp, 10, Duration.ofMinutes(10));

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("INVALID_OTP", "Invalid or expired verification code"));

        if (user.isEmailVerified()) {
            return UserSummaryResponse.from(user);
        }

        EmailOtp otpEntity = emailOtpRepository
                .findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                        normalizedEmail, OtpPurpose.EMAIL_VERIFICATION)
                .orElseThrow(() -> new BadRequestException("OTP_EXPIRED", "Verification code not found or expired"));

        Instant now = Instant.now();
        if (otpEntity.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("OTP_EXPIRED", "Verification code has expired. Please request a new one.");
        }

        if (otpEntity.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new BadRequestException("OTP_MAX_ATTEMPTS", "Maximum verification attempts exceeded. Please request a new code.");
        }

        if (!passwordEncoder.matches(request.otp().trim(), otpEntity.getOtpHash())) {
            otpEntity.setAttempts(otpEntity.getAttempts() + 1);
            emailOtpRepository.save(otpEntity);
            throw new BadRequestException("INVALID_OTP", "Invalid verification code");
        }

        otpEntity.setUsedAt(now);
        emailOtpRepository.save(otpEntity);

        user.setEmailVerified(true);
        User updated = userRepository.save(user);
        return UserSummaryResponse.from(updated);
    }

    @Transactional
    public void resendOtp(ResendOtpRequest request, String clientIp) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimitingService.checkAllowed("resend-otp", normalizedEmail, 3, Duration.ofMinutes(10));
        rateLimitingService.checkAllowed("resend-otp-ip", clientIp, 10, Duration.ofMinutes(10));

        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(user -> {
            if (!user.isEmailVerified() && user.isActive()) {
                emailOtpRepository.invalidateActiveOtps(normalizedEmail, OtpPurpose.EMAIL_VERIFICATION, Instant.now());
                NotificationStatus deliveryStatus = issueAndSendOtp(user);
                if (deliveryStatus == NotificationStatus.SKIPPED_NO_SMTP) {
                    throw new ServiceUnavailableException(
                            "SMTP_UNAVAILABLE",
                            "Email delivery is not configured on the server. Please configure valid SMTP credentials (for example, a Gmail address and 16-character App Password) to send OTP codes.");
                }
                if (deliveryStatus == NotificationStatus.FAILED) {
                    throw new ServiceUnavailableException(
                            "EMAIL_DELIVERY_FAILED",
                            "Unable to send verification email due to an SMTP authentication or connection failure. Please check the server SMTP configuration and try again.");
                }
            }
        });
    }

    @Transactional
    public SessionResult login(LoginRequest request, String clientIp, String userAgent) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimitingService.checkAllowed("login-email", normalizedEmail, 8, Duration.ofMinutes(5));
        rateLimitingService.checkAllowed("login-ip", clientIp, 20, Duration.ofMinutes(5));

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password"));

        if (!user.isActive()) {
            throw new ForbiddenException("ACCOUNT_DISABLED", "This account is deactivated. Please contact support.");
        }
        if (!user.isEmailVerified()) {
            throw new ForbiddenException("EMAIL_NOT_VERIFIED", "Please verify your email address before logging in.");
        }

        return createSession(user, clientIp, userAgent);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public SessionResult refresh(String rawRefreshToken, String clientIp, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Session expired. Please sign in again.");
        }

        String tokenHash = CookieUtil.sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Session expired. Please sign in again."));

        Instant now = Instant.now();
        User user = existing.getUser();

        if (existing.isRevoked()) {
            // Token reuse detected: revoke all active sessions for this user
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new UnauthorizedException("TOKEN_REUSE_DETECTED", "Session invalidated for security. Please sign in again.");
        }

        if (existing.getExpiresAt().isBefore(now) || !user.isActive() || !user.isEmailVerified()) {
            existing.setRevoked(true);
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Session expired. Please sign in again.");
        }

        existing.setRevoked(true);
        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        return createSession(user, clientIp, userAgent);
    }

    @Transactional
    public ResponseCookie logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String tokenHash = CookieUtil.sha256Hex(rawRefreshToken);
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
                if (!token.isRevoked()) {
                    token.setRevoked(true);
                    token.setRevokedAt(Instant.now());
                    refreshTokenRepository.save(token);
                }
            });
        }
        return cookieUtil.clearRefreshTokenCookie();
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        return UserSummaryResponse.from(user);
    }

    private SessionResult createSession(User user, String clientIp, String userAgent) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);

        String rawRefreshToken = CookieUtil.generateSecureToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(CookieUtil.sha256Hex(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshToken.setRevoked(false);
        refreshToken.setIpAddress(clientIp);
        refreshToken.setUserAgent(userAgent != null && userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent);
        refreshTokenRepository.save(refreshToken);

        long maxAgeSeconds = Math.max(1L, jwtService.getRefreshExpirationMs() / 1000L);
        ResponseCookie cookie = cookieUtil.createRefreshTokenCookie(rawRefreshToken, maxAgeSeconds);
        AuthResponse response = new AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessExpirationMs(),
                UserSummaryResponse.from(user)
        );
        return new SessionResult(response, cookie);
    }

    private NotificationStatus issueAndSendOtp(User user) {
        String otpCode = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        EmailOtp otp = new EmailOtp();
        otp.setUser(user);
        otp.setEmail(user.getEmail());
        otp.setOtpHash(passwordEncoder.encode(otpCode));
        otp.setPurpose(OtpPurpose.EMAIL_VERIFICATION);
        otp.setExpiresAt(Instant.now().plus(OTP_TTL));
        otp.setAttempts(0);
        emailOtpRepository.save(otp);

        NotificationStatus status = emailService.sendOtpEmail(user.getEmail(), user.getFullName(), otpCode);
        return status == null ? NotificationStatus.SENT : status;
    }
}
