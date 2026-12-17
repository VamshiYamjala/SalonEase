package com.salonease.servicecatalog.repository;

import com.salonease.servicecatalog.entity.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {
    List<ServiceCategory> findAllByActiveTrueOrderByDisplayOrderAscNameAsc();

    List<ServiceCategory> findAllByOrderByDisplayOrderAscNameAsc();

    Optional<ServiceCategory> findBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);
}
