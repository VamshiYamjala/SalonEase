package com.salonease.servicecatalog.dto;

import com.salonease.servicecatalog.entity.ServiceCategory;

public record CategoryResponse(
        Long id,
        String name,
        String slug,
        String description,
        int displayOrder,
        boolean active
) {
    public static CategoryResponse from(ServiceCategory c) {
        return new CategoryResponse(
                c.getId(),
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                c.getDisplayOrder(),
                c.isActive()
        );
    }
}
