package com.salonease.booking.dto;

import com.salonease.booking.entity.BookingStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateBookingStatusRequest(
        @NotNull(message = "Target booking status is required")
        BookingStatus status,

        @Size(max = 500)
        String reason
) {
}
