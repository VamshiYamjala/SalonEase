package com.salonease.servicecatalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 100, message = "Category name must be under 100 characters")
        String name,

        @Size(max = 120, message = "Slug must be under 120 characters")
        String slug,

        @Size(max = 500, message = "Description must be under 500 characters")
        String description,

        @Min(value = 0, message = "Display order must be zero or positive")
        Integer displayOrder,

        Boolean active
) {
}
