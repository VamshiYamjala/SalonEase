package com.salonease.payment.dto;

import jakarta.validation.constraints.NotNull;

public record GenerateQrRequest(
        @NotNull(message = "Booking ID is required")
        Long bookingId
) {
}
