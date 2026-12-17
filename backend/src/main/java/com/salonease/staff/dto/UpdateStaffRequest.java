package com.salonease.staff.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateStaffRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 120)
        String displayName,

        @Size(max = 100)
        String title,

        @Size(max = 2000)
        String bio,

        @Min(0) @Max(60)
        Integer experienceYears,

        @Size(max = 500)
        String avatarUrl,

        Boolean homeServiceEnabled,

        Boolean active,

        List<Long> serviceIds
) {
}
