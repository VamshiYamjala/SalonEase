package com.salonease.staff.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record StaffLeaveRequest(
        @NotNull(message = "Leave date is required")
        LocalDate leaveDate,
        boolean fullDay,
        LocalTime startTime,
        LocalTime endTime,
        @Size(max = 255)
        String reason
) {
}
