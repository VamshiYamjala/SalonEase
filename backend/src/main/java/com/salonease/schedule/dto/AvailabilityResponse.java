package com.salonease.schedule.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(
        LocalDate date,
        String timezone,
        int totalServiceDurationMinutes,
        int totalBufferMinutes,
        int travelBufferMinutes,
        BigDecimal subtotal,
        BigDecimal homeServiceFee,
        BigDecimal totalAmount,
        BigDecimal advanceRequired,
        BigDecimal balanceDue,
        List<AvailableSlot> slots
) {
    public record AvailableSlot(
            String startTime,
            String endTime,
            Instant appointmentStartUtc,
            Instant appointmentEndUtc,
            List<Long> availableStylistIds,
            Long recommendedStylistId
    ) {
    }
}
