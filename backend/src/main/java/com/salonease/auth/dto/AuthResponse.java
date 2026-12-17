package com.salonease.auth.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        UserSummaryResponse user
) {
}
