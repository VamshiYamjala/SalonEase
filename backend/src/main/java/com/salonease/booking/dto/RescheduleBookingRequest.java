package com.salonease.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record RescheduleBookingRequest(
        @NotNull(message = "New appointment start time is required")
        Instant newAppointmentStart,

        Long newStylistId,

        @Size(max = 500)
        String reason
) {
}
