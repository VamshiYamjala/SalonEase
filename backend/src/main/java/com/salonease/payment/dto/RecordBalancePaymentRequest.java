package com.salonease.payment.dto;

import com.salonease.payment.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RecordBalancePaymentRequest(
        @NotNull(message = "Booking ID is required")
        Long bookingId,

        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be positive")
        @Digits(integer = 8, fraction = 2)
        BigDecimal amount,

        @NotNull(message = "Payment method is required")
        PaymentMethod method,

        @Size(max = 120)
        String transactionReference,

        @Size(max = 500)
        String notes
) {
}
