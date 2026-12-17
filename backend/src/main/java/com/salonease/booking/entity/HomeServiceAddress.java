package com.salonease.booking.entity;

import com.salonease.homeservice.entity.ServiceArea;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "home_service_addresses")
public class HomeServiceAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_area_id", nullable = false)
    private ServiceArea serviceArea;

    @Column(name = "flat_house_no", nullable = false, length = 100)
    private String flatHouseNo;

    @Column(name = "street", nullable = false, length = 200)
    private String street;

    @Column(name = "area", nullable = false, length = 120)
    private String area;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "postal_code", nullable = false, length = 20)
    private String postalCode;

    @Column(name = "landmark", length = 200)
    private String landmark;

    @Column(name = "contact_phone", nullable = false, length = 20)
    private String contactPhone;

    @Column(name = "instructions", length = 500)
    private String instructions;

    @Column(name = "fee_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal feeSnapshot;

    @Column(name = "travel_buffer_snapshot", nullable = false)
    private int travelBufferSnapshot;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public ServiceArea getServiceArea() {
        return serviceArea;
    }

    public void setServiceArea(ServiceArea serviceArea) {
        this.serviceArea = serviceArea;
    }

    public String getFlatHouseNo() {
        return flatHouseNo;
    }

    public void setFlatHouseNo(String flatHouseNo) {
        this.flatHouseNo = flatHouseNo;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public BigDecimal getFeeSnapshot() {
        return feeSnapshot;
    }

    public void setFeeSnapshot(BigDecimal feeSnapshot) {
        this.feeSnapshot = feeSnapshot;
    }

    public int getTravelBufferSnapshot() {
        return travelBufferSnapshot;
    }

    public void setTravelBufferSnapshot(int travelBufferSnapshot) {
        this.travelBufferSnapshot = travelBufferSnapshot;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
