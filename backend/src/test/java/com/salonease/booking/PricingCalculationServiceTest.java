package com.salonease.booking;

import com.salonease.booking.service.PricingCalculationService;
import com.salonease.servicecatalog.entity.SalonService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PricingCalculationServiceTest {

    private SalonService service(String price, BigDecimal overridePct) {
        SalonService s = new SalonService();
        s.setPrice(new BigDecimal(price));
        s.setAdvancePercentageOverride(overridePct);
        return s;
    }

    @Test
    void computesExact20PercentAdvanceWithHomeServiceFee() {
        // Haircut 300 + Hair Spa 700 + Home-service 150 = 1150 -> 20% = 230.00
        List<SalonService> services = List.of(service("300.00", null), service("700.00", null));
        BigDecimal homeFee = new BigDecimal("150.00");
        BigDecimal total = new BigDecimal("1150.00");

        BigDecimal advance = PricingCalculationService.computeAdvanceAmount(
                services, homeFee, total, new BigDecimal("20.00"), new BigDecimal("50.00"));

        assertThat(advance).isEqualByComparingTo("230.00");
    }

    @Test
    void appliesMinimumAdvanceFloorAndCapsAtTotal() {
        List<SalonService> lowPrice = List.of(service("150.00", null));
        BigDecimal floorAdvance = PricingCalculationService.computeAdvanceAmount(
                lowPrice, BigDecimal.ZERO, new BigDecimal("150.00"),
                new BigDecimal("20.00"), new BigDecimal("50.00"));
        assertThat(floorAdvance).isEqualByComparingTo("50.00");

        List<SalonService> tinyPrice = List.of(service("30.00", null));
        BigDecimal cappedAdvance = PricingCalculationService.computeAdvanceAmount(
                tinyPrice, BigDecimal.ZERO, new BigDecimal("30.00"),
                new BigDecimal("20.00"), new BigDecimal("50.00"));
        assertThat(cappedAdvance).isEqualByComparingTo("30.00");
    }

    @Test
    void appliesServiceSpecificAdvanceOverrideWhenPresent() {
        List<SalonService> services = List.of(
                service("1000.00", new BigDecimal("30.00")),
                service("500.00", null)
        );
        BigDecimal total = new BigDecimal("1500.00");

        BigDecimal advance = PricingCalculationService.computeAdvanceAmount(
                services, BigDecimal.ZERO, total, new BigDecimal("20.00"), new BigDecimal("50.00"));
        // 30% of 1000 (300) + 20% of 500 (100) = 400.00
        assertThat(advance).isEqualByComparingTo("400.00");
    }
}
