package com.salonease.booking.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "salon_settings")
public class SalonSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "salon_name", nullable = false, length = 120)
    private String salonName;

    @Column(name = "salon_timezone", nullable = false, length = 64)
    private String salonTimezone = "Asia/Kolkata";

    @Column(name = "contact_email", nullable = false, length = 190)
    private String contactEmail;

    @Column(name = "contact_phone", nullable = false, length = 30)
    private String contactPhone;

    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @Column(name = "opening_time", nullable = false)
    private LocalTime openingTime;

    @Column(name = "closing_time", nullable = false)
    private LocalTime closingTime;

    @Column(name = "slot_interval_minutes", nullable = false)
    private int slotIntervalMinutes = 15;

    @Column(name = "min_cancellation_notice_hours", nullable = false)
    private int minCancellationNoticeHours = 6;

    @Column(name = "default_refund_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal defaultRefundPercentage;

    @Column(name = "cancellation_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal cancellationFee;

    @Column(name = "advance_refundable", nullable = false)
    private boolean advanceRefundable = true;

    @Column(name = "allow_reschedule_hours_before", nullable = false)
    private int allowRescheduleHoursBefore = 4;

    @Column(name = "max_reschedules_per_booking", nullable = false)
    private int maxReschedulesPerBooking = 2;

    @Column(name = "late_cancellation_policy", columnDefinition = "TEXT")
    private String lateCancellationPolicy;

    @Column(name = "no_show_policy", columnDefinition = "TEXT")
    private String noShowPolicy;

    @Column(name = "home_service_cancellation_policy", columnDefinition = "TEXT")
    private String homeServiceCancellationPolicy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public String getSalonName() {
        return salonName;
    }

    public void setSalonName(String salonName) {
        this.salonName = salonName;
    }

    public String getSalonTimezone() {
        return salonTimezone;
    }

    public void setSalonTimezone(String salonTimezone) {
        this.salonTimezone = salonTimezone;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }

    public int getSlotIntervalMinutes() {
        return slotIntervalMinutes;
    }

    public void setSlotIntervalMinutes(int slotIntervalMinutes) {
        this.slotIntervalMinutes = slotIntervalMinutes;
    }

    public int getMinCancellationNoticeHours() {
        return minCancellationNoticeHours;
    }

    public void setMinCancellationNoticeHours(int minCancellationNoticeHours) {
        this.minCancellationNoticeHours = minCancellationNoticeHours;
    }

    public BigDecimal getDefaultRefundPercentage() {
        return defaultRefundPercentage;
    }

    public void setDefaultRefundPercentage(BigDecimal defaultRefundPercentage) {
        this.defaultRefundPercentage = defaultRefundPercentage;
    }

    public BigDecimal getCancellationFee() {
        return cancellationFee;
    }

    public void setCancellationFee(BigDecimal cancellationFee) {
        this.cancellationFee = cancellationFee;
    }

    public boolean isAdvanceRefundable() {
        return advanceRefundable;
    }

    public void setAdvanceRefundable(boolean advanceRefundable) {
        this.advanceRefundable = advanceRefundable;
    }

    public int getAllowRescheduleHoursBefore() {
        return allowRescheduleHoursBefore;
    }

    public void setAllowRescheduleHoursBefore(int allowRescheduleHoursBefore) {
        this.allowRescheduleHoursBefore = allowRescheduleHoursBefore;
    }

    public int getMaxReschedulesPerBooking() {
        return maxReschedulesPerBooking;
    }

    public void setMaxReschedulesPerBooking(int maxReschedulesPerBooking) {
        this.maxReschedulesPerBooking = maxReschedulesPerBooking;
    }

    public String getLateCancellationPolicy() {
        return lateCancellationPolicy;
    }

    public void setLateCancellationPolicy(String lateCancellationPolicy) {
        this.lateCancellationPolicy = lateCancellationPolicy;
    }

    public String getNoShowPolicy() {
        return noShowPolicy;
    }

    public void setNoShowPolicy(String noShowPolicy) {
        this.noShowPolicy = noShowPolicy;
    }

    public String getHomeServiceCancellationPolicy() {
        return homeServiceCancellationPolicy;
    }

    public void setHomeServiceCancellationPolicy(String homeServiceCancellationPolicy) {
        this.homeServiceCancellationPolicy = homeServiceCancellationPolicy;
    }

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
