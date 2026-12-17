package com.salonease.servicecatalog.dto;

import com.salonease.servicecatalog.entity.SalonService;

import java.math.BigDecimal;

public record ServiceResponse(
        Long id,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String name,
        String slug,
        String description,
        BigDecimal price,
        int durationMinutes,
        int bufferMinutes,
        String imageUrl,
        boolean homeServiceAvailable,
        BigDecimal advancePercentageOverride,
        boolean active
) {
    public static ServiceResponse from(SalonService s) {
        return new ServiceResponse(
                s.getId(),
                s.getCategory().getId(),
                s.getCategory().getName(),
                s.getCategory().getSlug(),
                s.getName(),
                s.getSlug(),
                s.getDescription(),
                s.getPrice(),
                s.getDurationMinutes(),
                s.getBufferMinutes(),
                s.getImageUrl(),
                s.isHomeServiceAvailable(),
                s.getAdvancePercentageOverride(),
                s.isActive()
        );
    }
}
