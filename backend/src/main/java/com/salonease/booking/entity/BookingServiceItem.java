package com.salonease.booking.entity;

import com.salonease.servicecatalog.entity.SalonService;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "booking_services")
public class BookingServiceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private SalonService service;

    @Column(name = "service_name_snapshot", nullable = false, length = 140)
    private String serviceNameSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "duration_snapshot", nullable = false)
    private int durationSnapshot;

    @Column(name = "buffer_snapshot", nullable = false)
    private int bufferSnapshot = 0;

    @Column(name = "quantity", nullable = false)
    private int quantity = 1;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public SalonService getService() {
        return service;
    }

    public void setService(SalonService service) {
        this.service = service;
    }

    public String getServiceNameSnapshot() {
        return serviceNameSnapshot;
    }

    public void setServiceNameSnapshot(String serviceNameSnapshot) {
        this.serviceNameSnapshot = serviceNameSnapshot;
    }

    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    public void setUnitPriceSnapshot(BigDecimal unitPriceSnapshot) {
        this.unitPriceSnapshot = unitPriceSnapshot;
    }

    public int getDurationSnapshot() {
        return durationSnapshot;
    }

    public void setDurationSnapshot(int durationSnapshot) {
        this.durationSnapshot = durationSnapshot;
    }

    public int getBufferSnapshot() {
        return bufferSnapshot;
    }

    public void setBufferSnapshot(int bufferSnapshot) {
        this.bufferSnapshot = bufferSnapshot;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }
}
