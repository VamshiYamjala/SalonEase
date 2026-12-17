package com.salonease.homeservice.repository;

import com.salonease.homeservice.entity.ServiceArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceAreaRepository extends JpaRepository<ServiceArea, Long> {
    List<ServiceArea> findAllByActiveTrueOrderByCityAscAreaNameAsc();

    List<ServiceArea> findAllByOrderByCityAscAreaNameAsc();

    Optional<ServiceArea> findByIdAndActiveTrue(Long id);
}
