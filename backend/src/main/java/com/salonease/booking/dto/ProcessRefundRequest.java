package com.salonease.booking.dto;

import jakarta.validation.constraints.Size;

public record ProcessRefundRequest(
        boolean approve,

        @Size(max = 120)
        String externalRefundReference,

        @Size(max = 30)
        String method,

        @Size(max = 500)
        String notes
) {
}
