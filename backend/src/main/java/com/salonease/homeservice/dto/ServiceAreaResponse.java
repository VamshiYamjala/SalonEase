package com.salonease.homeservice.dto;

import com.salonease.homeservice.entity.ServiceArea;

import java.math.BigDecimal;

public record ServiceAreaResponse(
        Long id,
        String areaName,
        String city,
        String postalCode,
        BigDecimal baseCharge,
        BigDecimal minBookingAmount,
        int travelBufferMinutes,
        boolean active
) {
    public static ServiceAreaResponse from(ServiceArea area) {
        return new ServiceAreaResponse(
                area.getId(),
                area.getAreaName(),
                area.getCity(),
                area.getPostalCode(),
                area.getBaseCharge(),
                area.getMinBookingAmount(),
                area.getTravelBufferMinutes(),
                area.isActive()
        );
    }
}
