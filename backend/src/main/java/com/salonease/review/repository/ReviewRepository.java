package com.salonease.review.repository;

import com.salonease.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    @Query("""
            SELECT r FROM Review r
            JOIN FETCH r.customer c
            JOIN FETCH r.stylist st
            JOIN FETCH r.booking b
            WHERE r.approved = true
              AND (:stylistId IS NULL OR st.id = :stylistId)
            ORDER BY r.createdAt DESC
            """)
    List<Review> findApprovedWithDetails(@Param("stylistId") Long stylistId);
}
