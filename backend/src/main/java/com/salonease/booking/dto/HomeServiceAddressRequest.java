package com.salonease.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record HomeServiceAddressRequest(
        @NotBlank(message = "Flat/House number is required")
        @Size(max = 100)
        String flatHouseNo,

        @NotBlank(message = "Street is required")
        @Size(max = 200)
        String street,

        @Size(max = 120)
        String area,

        @Size(max = 100)
        String city,

        @Size(max = 20)
        String postalCode,

        @Size(max = 200)
        String landmark,

        @NotBlank(message = "Contact phone is required")
        @Pattern(regexp = "^[+0-9\\s-]{8,20}$", message = "Valid contact phone is required")
        String contactPhone,

        @Size(max = 500)
        String instructions
) {
}
