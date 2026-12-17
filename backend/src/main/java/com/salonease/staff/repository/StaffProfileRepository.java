package com.salonease.staff.repository;

import com.salonease.staff.entity.StaffProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, Long> {

    @Query("""
            SELECT DISTINCT sp FROM StaffProfile sp
            LEFT JOIN FETCH sp.services s
            JOIN FETCH sp.user u
            WHERE (:activeOnly = false OR sp.active = true)
              AND (:homeServiceOnly = false OR sp.homeServiceEnabled = true)
            ORDER BY sp.displayName ASC
            """)
    List<StaffProfile> findAllWithDetails(
            @Param("activeOnly") boolean activeOnly,
            @Param("homeServiceOnly") boolean homeServiceOnly
    );

    @Query("""
            SELECT sp FROM StaffProfile sp
            LEFT JOIN FETCH sp.services
            JOIN FETCH sp.user
            WHERE sp.id = :id
            """)
    Optional<StaffProfile> findByIdWithDetails(@Param("id") Long id);

    Optional<StaffProfile> findByUserId(Long userId);
}
