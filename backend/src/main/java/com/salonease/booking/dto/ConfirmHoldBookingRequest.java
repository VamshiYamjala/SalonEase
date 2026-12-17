package com.salonease.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConfirmHoldBookingRequest(
        @NotNull(message = "Hold booking ID is required")
        Long holdId,

        @Size(max = 1000)
        String notes
) {
}
