package com.salonease.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelBookingRequest(
        @NotBlank(message = "Cancellation reason is required")
        @Size(max = 500)
        String reason
) {
}
