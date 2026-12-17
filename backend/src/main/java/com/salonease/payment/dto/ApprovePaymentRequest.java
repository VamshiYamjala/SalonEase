package com.salonease.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ApprovePaymentRequest(
        @NotNull(message = "Actual credited amount is required")
        @DecimalMin(value = "0.01", message = "Credited amount must be positive")
        @Digits(integer = 8, fraction = 2)
        BigDecimal actualCreditedAmount,

        @Size(max = 500)
        String verificationNotes
) {
}
