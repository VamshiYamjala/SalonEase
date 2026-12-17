package com.salonease.payment.dto;

import com.salonease.payment.entity.SalonPaymentSettings;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PaymentSettingsDto(
        @NotBlank(message = "Merchant UPI ID is required")
        @Size(max = 120)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+$", message = "Enter a valid UPI ID (e.g. salon@okaxis)")
        String merchantUpiId,

        @NotBlank(message = "Merchant display name is required")
        @Size(max = 120)
        String merchantDisplayName,

        @NotNull
        @DecimalMin("1.00")
        @DecimalMax("100.00")
        BigDecimal advancePercentage,

        @NotNull
        @DecimalMin("0.00")
        BigDecimal minimumAdvanceAmount,

        @Size(max = 2000)
        String paymentInstructions,

        @Min(5) @Max(1440)
        int reviewEscalationMinutes,

        @Min(1) @Max(10)
        int maxPaymentRetries,

        @Min(2) @Max(60)
        int holdDurationMinutes
) {
    public static PaymentSettingsDto from(SalonPaymentSettings s) {
        return new PaymentSettingsDto(
                s.getMerchantUpiId(),
                s.getMerchantDisplayName(),
                s.getAdvancePercentage(),
                s.getMinimumAdvanceAmount(),
                s.getPaymentInstructions(),
                s.getReviewEscalationMinutes(),
                s.getMaxPaymentRetries(),
                s.getHoldDurationMinutes()
        );
    }
}
