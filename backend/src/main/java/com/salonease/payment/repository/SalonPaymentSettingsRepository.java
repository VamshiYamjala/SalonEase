package com.salonease.payment.repository;

import com.salonease.payment.entity.SalonPaymentSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SalonPaymentSettingsRepository extends JpaRepository<SalonPaymentSettings, Long> {
    Optional<SalonPaymentSettings> findTopByActiveTrueOrderByIdAsc();
}
