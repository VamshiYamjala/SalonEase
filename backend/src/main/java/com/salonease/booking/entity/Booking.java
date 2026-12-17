package com.salonease.booking.entity;

import com.salonease.common.BaseEntity;
import com.salonease.homeservice.entity.ServiceArea;
import com.salonease.payment.entity.PaymentStatus;
import com.salonease.staff.entity.StaffProfile;
import com.salonease.user.entity.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_reference", nullable = false, unique = true, length = 40)
    private String bookingReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stylist_id", nullable = false)
    private StaffProfile stylist;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", nullable = false, length = 20)
    private BookingType bookingType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_area_id")
    private ServiceArea serviceArea;

    @Column(name = "appointment_start", nullable = false)
    private Instant appointmentStart;

    @Column(name = "appointment_end", nullable = false)
    private Instant appointmentEnd;

    @Column(name = "effective_block_start", nullable = false)
    private Instant effectiveBlockStart;

    @Column(name = "effective_block_end", nullable = false)
    private Instant effectiveBlockEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private BookingStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "home_service_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal homeServiceFee = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "advance_required", nullable = false, precision = 10, scale = 2)
    private BigDecimal advanceRequired;

    @Column(name = "advance_paid", nullable = false, precision = 10, scale = 2)
    private BigDecimal advancePaid = BigDecimal.ZERO;

    @Column(name = "balance_due", nullable = false, precision = 10, scale = 2)
    private BigDecimal balanceDue;

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    @Column(name = "coupon_code", length = 50)
    private String couponCode;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "reschedule_count", nullable = false)
    private int rescheduleCount = 0;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingServiceItem> services = new ArrayList<>();

    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private HomeServiceAddress homeServiceAddress;

    public Long getId() {
        return id;
    }

    public String getBookingReference() {
        return bookingReference;
    }

    public void setBookingReference(String bookingReference) {
        this.bookingReference = bookingReference;
    }

    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User customer) {
        this.customer = customer;
    }

    public StaffProfile getStylist() {
        return stylist;
    }

    public void setStylist(StaffProfile stylist) {
        this.stylist = stylist;
    }

    public BookingType getBookingType() {
        return bookingType;
    }

    public void setBookingType(BookingType bookingType) {
        this.bookingType = bookingType;
    }

    public ServiceArea getServiceArea() {
        return serviceArea;
    }

    public void setServiceArea(ServiceArea serviceArea) {
        this.serviceArea = serviceArea;
    }

    public Instant getAppointmentStart() {
        return appointmentStart;
    }

    public void setAppointmentStart(Instant appointmentStart) {
        this.appointmentStart = appointmentStart;
    }

    public Instant getAppointmentEnd() {
        return appointmentEnd;
    }

    public void setAppointmentEnd(Instant appointmentEnd) {
        this.appointmentEnd = appointmentEnd;
    }

    public Instant getEffectiveBlockStart() {
        return effectiveBlockStart;
    }

    public void setEffectiveBlockStart(Instant effectiveBlockStart) {
        this.effectiveBlockStart = effectiveBlockStart;
    }

    public Instant getEffectiveBlockEnd() {
        return effectiveBlockEnd;
    }

    public void setEffectiveBlockEnd(Instant effectiveBlockEnd) {
        this.effectiveBlockEnd = effectiveBlockEnd;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getHomeServiceFee() {
        return homeServiceFee;
    }

    public void setHomeServiceFee(BigDecimal homeServiceFee) {
        this.homeServiceFee = homeServiceFee;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getAdvanceRequired() {
        return advanceRequired;
    }

    public void setAdvanceRequired(BigDecimal advanceRequired) {
        this.advanceRequired = advanceRequired;
    }

    public BigDecimal getAdvancePaid() {
        return advancePaid;
    }

    public void setAdvancePaid(BigDecimal advancePaid) {
        this.advancePaid = advancePaid;
    }

    public BigDecimal getBalanceDue() {
        return balanceDue;
    }

    public void setBalanceDue(BigDecimal balanceDue) {
        this.balanceDue = balanceDue;
    }

    public Instant getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public void setHoldExpiresAt(Instant holdExpiresAt) {
        this.holdExpiresAt = holdExpiresAt;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getRescheduleCount() {
        return rescheduleCount;
    }

    public void setRescheduleCount(int rescheduleCount) {
        this.rescheduleCount = rescheduleCount;
    }

    public List<BookingServiceItem> getServices() {
        return services;
    }

    public void setServices(List<BookingServiceItem> services) {
        this.services = services;
    }

    public HomeServiceAddress getHomeServiceAddress() {
        return homeServiceAddress;
    }

    public void setHomeServiceAddress(HomeServiceAddress homeServiceAddress) {
        this.homeServiceAddress = homeServiceAddress;
    }
}
