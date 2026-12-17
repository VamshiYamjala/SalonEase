package com.salonease.payment.repository;

import com.salonease.payment.entity.Payment;
import com.salonease.payment.entity.PaymentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    boolean existsByBookingIdAndPaymentType(Long bookingId, PaymentType paymentType);

    Optional<Payment> findByBookingIdAndPaymentType(Long bookingId, PaymentType paymentType);

    List<Payment> findAllByBookingIdOrderByReceivedAtAsc(Long bookingId);

    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            WHERE b.customer.id = :customerId
            ORDER BY p.receivedAt DESC
            """)
    List<Payment> findAllByCustomerIdWithBooking(@Param("customerId") Long customerId);

    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            LEFT JOIN FETCH b.services
            WHERE p.id = :id
            """)
    Optional<Payment> findByIdWithBookingDetails(@Param("id") Long id);
}
