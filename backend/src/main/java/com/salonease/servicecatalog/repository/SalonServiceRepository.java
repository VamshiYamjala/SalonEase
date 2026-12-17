package com.salonease.servicecatalog.repository;

import com.salonease.servicecatalog.entity.SalonService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SalonServiceRepository extends JpaRepository<SalonService, Long> {

    @Query("""
            SELECT s FROM SalonService s
            JOIN FETCH s.category c
            WHERE (:activeOnly = false OR (s.active = true AND c.active = true))
              AND (:categoryId IS NULL OR c.id = :categoryId)
              AND (:homeServiceOnly = false OR s.homeServiceAvailable = true)
              AND (:search IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.description) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY c.displayOrder ASC, s.name ASC
            """)
    List<SalonService> searchServices(
            @Param("activeOnly") boolean activeOnly,
            @Param("categoryId") Long categoryId,
            @Param("homeServiceOnly") boolean homeServiceOnly,
            @Param("search") String search
    );

    @Query("SELECT s FROM SalonService s JOIN FETCH s.category WHERE s.id = :id")
    Optional<SalonService> findByIdWithCategory(@Param("id") Long id);

    Optional<SalonService> findBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);

    List<SalonService> findAllByIdInAndActiveTrue(List<Long> ids);
}
