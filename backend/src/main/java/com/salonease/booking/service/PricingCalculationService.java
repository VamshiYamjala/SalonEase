package com.salonease.booking.service;

import com.salonease.booking.entity.BookingType;
import com.salonease.exception.BadRequestException;
import com.salonease.homeservice.entity.ServiceArea;
import com.salonease.homeservice.repository.ServiceAreaRepository;
import com.salonease.payment.entity.SalonPaymentSettings;
import com.salonease.payment.repository.SalonPaymentSettingsRepository;
import com.salonease.servicecatalog.entity.SalonService;
import com.salonease.servicecatalog.repository.SalonServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class PricingCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final SalonServiceRepository serviceRepository;
    private final ServiceAreaRepository serviceAreaRepository;
    private final SalonPaymentSettingsRepository paymentSettingsRepository;

    public PricingCalculationService(SalonServiceRepository serviceRepository,
                                     ServiceAreaRepository serviceAreaRepository,
                                     SalonPaymentSettingsRepository paymentSettingsRepository) {
        this.serviceRepository = serviceRepository;
        this.serviceAreaRepository = serviceAreaRepository;
        this.paymentSettingsRepository = paymentSettingsRepository;
    }

    public record BookingCalculation(
            List<SalonService> services,
            ServiceArea serviceArea,
            int totalServiceDurationMinutes,
            int totalBufferMinutes,
            int travelBufferMinutes,
            BigDecimal subtotal,
            BigDecimal homeServiceFee,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            BigDecimal advanceRequired,
            BigDecimal balanceDue,
            int holdDurationMinutes
    ) {
    }

    @Transactional(readOnly = true)
    public BookingCalculation calculateQuote(List<Long> requestedServiceIds,
                                             BookingType bookingType,
                                             Long serviceAreaId) {
        if (requestedServiceIds == null || requestedServiceIds.isEmpty()) {
            throw new BadRequestException("SERVICES_REQUIRED", "Select at least one service");
        }

        Set<Long> uniqueIds = new LinkedHashSet<>(requestedServiceIds);
        List<SalonService> services = serviceRepository.findAllByIdInAndActiveTrue(List.copyOf(uniqueIds));
        if (services.size() != uniqueIds.size()) {
            throw new BadRequestException("SERVICE_UNAVAILABLE",
                    "One or more selected services are unavailable or inactive");
        }
        for (SalonService s : services) {
            if (!s.getCategory().isActive()) {
                throw new BadRequestException("SERVICE_UNAVAILABLE",
                        "Service '" + s.getName() + "' belongs to an inactive category");
            }
        }

        int totalServiceDuration = services.stream().mapToInt(SalonService::getDurationMinutes).sum();
        int totalBuffer = services.stream().mapToInt(SalonService::getBufferMinutes).sum();

        BigDecimal subtotal = services.stream()
                .map(SalonService::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        ServiceArea area = null;
        BigDecimal homeServiceFee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int travelBuffer = 0;

        if (bookingType == BookingType.HOME_SERVICE) {
            for (SalonService s : services) {
                if (!s.isHomeServiceAvailable()) {
                    throw new BadRequestException("HOME_SERVICE_UNAVAILABLE",
                            "Service '" + s.getName() + "' is only available in-salon");
                }
            }
            if (serviceAreaId == null) {
                throw new BadRequestException("SERVICE_AREA_REQUIRED",
                        "Please select a serviceable area for home service");
            }
            area = serviceAreaRepository.findByIdAndActiveTrue(serviceAreaId)
                    .orElseThrow(() -> new BadRequestException("AREA_NOT_SUPPORTED",
                            "Home service is not supported in the selected area"));
            if (subtotal.compareTo(area.getMinBookingAmount()) < 0) {
                throw new BadRequestException("MIN_BOOKING_NOT_MET",
                        "Minimum service subtotal of ₹" + area.getMinBookingAmount()
                                + " is required for home service in " + area.getAreaName());
            }
            homeServiceFee = area.getBaseCharge().setScale(2, RoundingMode.HALF_UP);
            travelBuffer = area.getTravelBufferMinutes();
        }

        SalonPaymentSettings paymentSettings = paymentSettingsRepository.findTopByActiveTrueOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Active salon payment settings missing"));

        BigDecimal discountAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(homeServiceFee).subtract(discountAmount)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal advanceRequired = computeAdvanceAmount(
                services,
                homeServiceFee,
                totalAmount,
                paymentSettings.getAdvancePercentage(),
                paymentSettings.getMinimumAdvanceAmount()
        );
        BigDecimal balanceDue = totalAmount.subtract(advanceRequired).setScale(2, RoundingMode.HALF_UP);

        return new BookingCalculation(
                services,
                area,
                totalServiceDuration,
                totalBuffer,
                travelBuffer,
                subtotal,
                homeServiceFee,
                discountAmount,
                totalAmount,
                advanceRequired,
                balanceDue,
                paymentSettings.getHoldDurationMinutes()
        );
    }

    /**
     * Formula: advance = min(total, max(minimumAdvance, computedPercentageAdvance))
     * Rounded to 2 decimal places using HALF_UP.
     */
    public static BigDecimal computeAdvanceAmount(List<SalonService> services,
                                                  BigDecimal homeServiceFee,
                                                  BigDecimal totalAmount,
                                                  BigDecimal defaultAdvancePct,
                                                  BigDecimal minimumAdvance) {
        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        boolean hasOverride = services.stream().anyMatch(s -> s.getAdvancePercentageOverride() != null);
        BigDecimal percentageAdvance;
        if (!hasOverride) {
            percentageAdvance = totalAmount.multiply(defaultAdvancePct)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        } else {
            BigDecimal sum = BigDecimal.ZERO;
            for (SalonService s : services) {
                BigDecimal pct = s.getAdvancePercentageOverride() != null
                        ? s.getAdvancePercentageOverride()
                        : defaultAdvancePct;
                sum = sum.add(s.getPrice().multiply(pct).divide(HUNDRED, 4, RoundingMode.HALF_UP));
            }
            if (homeServiceFee != null && homeServiceFee.compareTo(BigDecimal.ZERO) > 0) {
                sum = sum.add(homeServiceFee.multiply(defaultAdvancePct).divide(HUNDRED, 4, RoundingMode.HALF_UP));
            }
            percentageAdvance = sum.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal floored = percentageAdvance.max(minimumAdvance.setScale(2, RoundingMode.HALF_UP));
        return floored.min(totalAmount).setScale(2, RoundingMode.HALF_UP);
    }
}
