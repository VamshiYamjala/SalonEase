package com.salonease.booking.repository;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT b FROM Booking b
            WHERE b.stylist.id = :stylistId
              AND b.effectiveBlockEnd > :rangeStart
              AND b.effectiveBlockStart < :rangeEnd
              AND (
                  b.status IN ('PAYMENT_SUBMITTED', 'CONFIRMED', 'IN_PROGRESS')
                  OR (b.status = 'PAYMENT_REQUIRED' AND b.holdExpiresAt > :now)
              )
            """)
    List<Booking> findBlockingBookings(
            @Param("stylistId") Long stylistId,
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd,
            @Param("now") Instant now
    );

    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.stylist.id = :stylistId
              AND (:excludeBookingId IS NULL OR b.id <> :excludeBookingId)
              AND b.effectiveBlockEnd > :blockStart
              AND b.effectiveBlockStart < :blockEnd
              AND (
                  b.status IN ('PAYMENT_SUBMITTED', 'CONFIRMED', 'IN_PROGRESS')
                  OR (b.status = 'PAYMENT_REQUIRED' AND b.holdExpiresAt > :now)
              )
            """)
    boolean existsOverlappingBooking(
            @Param("stylistId") Long stylistId,
            @Param("excludeBookingId") Long excludeBookingId,
            @Param("blockStart") Instant blockStart,
            @Param("blockEnd") Instant blockEnd,
            @Param("now") Instant now
    );

    @Query("SELECT b.id FROM Booking b WHERE b.status = :status AND b.holdExpiresAt <= :now")
    List<Long> findExpiredHoldIds(@Param("status") BookingStatus status, @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.stylist st
            JOIN FETCH b.customer c
            LEFT JOIN FETCH b.services
            LEFT JOIN FETCH b.homeServiceAddress
            WHERE b.id = :id
            """)
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.stylist st
            LEFT JOIN FETCH b.services
            LEFT JOIN FETCH b.homeServiceAddress
            WHERE b.customer.id = :customerId
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findByCustomerIdWithDetails(@Param("customerId") Long customerId);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            LEFT JOIN FETCH b.services
            LEFT JOIN FETCH b.homeServiceAddress
            WHERE st.id = :stylistId
            ORDER BY b.appointmentStart ASC
            """)
    List<Booking> findByStylistIdWithDetails(@Param("stylistId") Long stylistId);

    Optional<Booking> findByBookingReference(String bookingReference);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            LEFT JOIN FETCH b.services
            LEFT JOIN FETCH b.homeServiceAddress
            ORDER BY b.appointmentStart DESC
            """)
    List<Booking> findAllWithDetails();

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            WHERE b.status = :status
              AND b.appointmentStart >= :start
              AND b.appointmentStart <= :end
            """)
    List<Booking> findByStatusAndAppointmentStartBetween(
            @Param("status") BookingStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end
    );
}
