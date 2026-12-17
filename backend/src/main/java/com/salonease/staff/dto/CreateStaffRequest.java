package com.salonease.staff.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record CreateStaffRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        @Size(max = 190)
        String email,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[+0-9\\s-]{8,20}$", message = "Valid phone number is required")
        String phone,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 100)
        String password,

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

        List<Long> serviceIds
) {
}
