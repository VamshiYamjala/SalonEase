package com.salonease.booking.repository;

import com.salonease.booking.entity.SalonSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SalonSettingsRepository extends JpaRepository<SalonSettings, Long> {
    Optional<SalonSettings> findTopByOrderByIdAsc();
}
