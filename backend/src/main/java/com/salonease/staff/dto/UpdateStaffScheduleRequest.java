package com.salonease.staff.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record UpdateStaffScheduleRequest(
        @NotEmpty(message = "Schedule days are required")
        @Valid
        List<StaffScheduleDayDto> days
) {
}
