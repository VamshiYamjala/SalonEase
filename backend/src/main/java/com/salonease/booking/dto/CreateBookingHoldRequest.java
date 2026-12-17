package com.salonease.booking.dto;

import com.salonease.booking.entity.BookingType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record CreateBookingHoldRequest(
        @NotEmpty(message = "Select at least one service")
        List<Long> serviceIds,

        Long stylistId,

        @NotNull(message = "Booking type is required")
        BookingType bookingType,

        @NotNull(message = "Appointment start time is required")
        Instant appointmentStart,

        Long serviceAreaId,

        @Valid
        HomeServiceAddressRequest homeServiceAddress,

        @Size(max = 1000)
        String notes
) {
}
