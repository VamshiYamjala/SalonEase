package com.salonease.auth.repository;

import com.salonease.auth.entity.EmailOtp;
import com.salonease.auth.entity.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {

    Optional<EmailOtp> findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
            String email, OtpPurpose purpose);

    @Modifying
    @Query("UPDATE EmailOtp o SET o.usedAt = :now WHERE LOWER(o.email) = LOWER(:email) AND o.purpose = :purpose AND o.usedAt IS NULL")
    int invalidateActiveOtps(@Param("email") String email, @Param("purpose") OtpPurpose purpose, @Param("now") Instant now);
}
