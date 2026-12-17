package com.salonease.payment.repository;

import com.salonease.payment.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    Optional<Refund> findByCancellationId(Long cancellationId);
}
