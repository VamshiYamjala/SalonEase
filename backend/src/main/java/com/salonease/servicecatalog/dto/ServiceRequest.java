package com.salonease.servicecatalog.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ServiceRequest(
        @NotNull(message = "Category is required")
        Long categoryId,

        @NotBlank(message = "Service name is required")
        @Size(max = 140, message = "Service name must be under 140 characters")
        String name,

        @Size(max = 160, message = "Slug must be under 160 characters")
        String slug,

        @Size(max = 4000, message = "Description is too long")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "1.00", message = "Price must be at least ₹1.00")
        @Digits(integer = 8, fraction = 2, message = "Invalid price format")
        BigDecimal price,

        @NotNull(message = "Duration is required")
        @Min(value = 5, message = "Duration must be at least 5 minutes")
        @Max(value = 600, message = "Duration cannot exceed 600 minutes")
        Integer durationMinutes,

        @Min(value = 0, message = "Buffer cannot be negative")
        @Max(value = 180, message = "Buffer cannot exceed 180 minutes")
        Integer bufferMinutes,

        @Size(max = 500, message = "Image URL is too long")
        String imageUrl,

        Boolean homeServiceAvailable,

        @DecimalMin(value = "0.00", message = "Advance override must be non-negative")
        @DecimalMax(value = "100.00", message = "Advance override cannot exceed 100%")
        BigDecimal advancePercentageOverride,

        Boolean active
) {
}
