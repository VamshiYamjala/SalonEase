package com.salonease.booking.dto;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.entity.BookingType;
import com.salonease.booking.entity.HomeServiceAddress;
import com.salonease.payment.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record BookingResponse(
        Long id,
        String bookingReference,
        Long customerId,
        String customerName,
        Long stylistId,
        String stylistName,
        BookingType bookingType,
        Instant appointmentStart,
        Instant appointmentEnd,
        BookingStatus status,
        PaymentStatus paymentStatus,
        BigDecimal subtotal,
        BigDecimal homeServiceFee,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        BigDecimal advanceRequired,
        BigDecimal advancePaid,
        BigDecimal balanceDue,
        Instant holdExpiresAt,
        String notes,
        int rescheduleCount,
        Instant createdAt,
        List<ServiceItemDto> services,
        AddressDto homeServiceAddress
) {
    public record ServiceItemDto(
            Long serviceId,
            String serviceName,
            BigDecimal unitPrice,
            int durationMinutes,
            int bufferMinutes,
            int quantity,
            BigDecimal totalPrice
    ) {
    }

    public record AddressDto(
            Long serviceAreaId,
            String flatHouseNo,
            String street,
            String area,
            String city,
            String postalCode,
            String landmark,
            String contactPhone,
            String instructions
    ) {
        public static AddressDto from(HomeServiceAddress a) {
            if (a == null) return null;
            return new AddressDto(
                    a.getServiceArea().getId(),
                    a.getFlatHouseNo(),
                    a.getStreet(),
                    a.getArea(),
                    a.getCity(),
                    a.getPostalCode(),
                    a.getLandmark(),
                    a.getContactPhone(),
                    a.getInstructions()
            );
        }
    }

    public static BookingResponse from(Booking b) {
        List<ServiceItemDto> items = b.getServices().stream()
                .map(i -> new ServiceItemDto(
                        i.getService().getId(),
                        i.getServiceNameSnapshot(),
                        i.getUnitPriceSnapshot(),
                        i.getDurationSnapshot(),
                        i.getBufferSnapshot(),
                        i.getQuantity(),
                        i.getTotalPrice()
                ))
                .toList();

        return new BookingResponse(
                b.getId(),
                b.getBookingReference(),
                b.getCustomer().getId(),
                b.getCustomer().getFullName(),
                b.getStylist().getId(),
                b.getStylist().getDisplayName(),
                b.getBookingType(),
                b.getAppointmentStart(),
                b.getAppointmentEnd(),
                b.getStatus(),
                b.getPaymentStatus(),
                b.getSubtotal(),
                b.getHomeServiceFee(),
                b.getDiscountAmount(),
                b.getTotalAmount(),
                b.getAdvanceRequired(),
                b.getAdvancePaid(),
                b.getBalanceDue(),
                b.getHoldExpiresAt(),
                b.getNotes(),
                b.getRescheduleCount(),
                b.getCreatedAt(),
                items,
                AddressDto.from(b.getHomeServiceAddress())
        );
    }
}
