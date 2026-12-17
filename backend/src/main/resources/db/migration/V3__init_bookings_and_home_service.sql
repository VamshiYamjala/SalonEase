-- V3: Service areas, bookings, booking services snapshots, home-service addresses, cancellations, reschedules

CREATE TABLE service_areas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    area_name VARCHAR(120) NOT NULL,
    city VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    base_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    min_booking_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    travel_buffer_minutes INT NOT NULL DEFAULT 30,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_service_areas_city_area_postal (city, area_name, postal_code),
    INDEX idx_service_areas_active (active),
    INDEX idx_service_areas_postal (postal_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_reference VARCHAR(40) NOT NULL,
    customer_id BIGINT NOT NULL,
    stylist_id BIGINT NOT NULL,
    booking_type VARCHAR(20) NOT NULL,
    service_area_id BIGINT NULL,
    appointment_start DATETIME(6) NOT NULL,
    appointment_end DATETIME(6) NOT NULL,
    effective_block_start DATETIME(6) NOT NULL,
    effective_block_end DATETIME(6) NOT NULL,
    status VARCHAR(30) NOT NULL,
    payment_status VARCHAR(30) NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    home_service_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(10, 2) NOT NULL,
    advance_required DECIMAL(10, 2) NOT NULL,
    advance_paid DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    balance_due DECIMAL(10, 2) NOT NULL,
    hold_expires_at DATETIME(6) NULL,
    coupon_code VARCHAR(50) NULL,
    notes TEXT NULL,
    reschedule_count INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_bookings_reference (booking_reference),
    CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_stylist FOREIGN KEY (stylist_id) REFERENCES staff_profiles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_service_area FOREIGN KEY (service_area_id) REFERENCES service_areas (id) ON DELETE SET NULL,
    INDEX idx_bookings_customer (customer_id),
    INDEX idx_bookings_stylist_block (stylist_id, effective_block_start, effective_block_end),
    INDEX idx_bookings_status (status),
    INDEX idx_bookings_payment_status (payment_status),
    INDEX idx_bookings_appointment_start (appointment_start),
    INDEX idx_bookings_hold_expiry (status, hold_expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE booking_services (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    service_name_snapshot VARCHAR(140) NOT NULL,
    unit_price_snapshot DECIMAL(10, 2) NOT NULL,
    duration_snapshot INT NOT NULL,
    buffer_snapshot INT NOT NULL DEFAULT 0,
    quantity INT NOT NULL DEFAULT 1,
    total_price DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_services_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_services_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE RESTRICT,
    INDEX idx_booking_services_booking (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE booking_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    from_status VARCHAR(30) NULL,
    to_status VARCHAR(30) NOT NULL,
    changed_by BIGINT NULL,
    reason VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_status_history_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_status_history_user FOREIGN KEY (changed_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_booking_status_history_booking (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE home_service_addresses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    service_area_id BIGINT NOT NULL,
    flat_house_no VARCHAR(100) NOT NULL,
    street VARCHAR(200) NOT NULL,
    area VARCHAR(120) NOT NULL,
    city VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    landmark VARCHAR(200) NULL,
    contact_phone VARCHAR(20) NOT NULL,
    instructions VARCHAR(500) NULL,
    fee_snapshot DECIMAL(10, 2) NOT NULL,
    travel_buffer_snapshot INT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_home_service_addresses_booking (booking_id),
    CONSTRAINT fk_home_service_addresses_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_home_service_addresses_area FOREIGN KEY (service_area_id) REFERENCES service_areas (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE booking_cancellations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    requested_by BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    policy_refund_eligible BOOLEAN NOT NULL DEFAULT FALSE,
    calculated_refund_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL,
    reviewed_by BIGINT NULL,
    review_notes VARCHAR(500) NULL,
    reviewed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_cancellations_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_cancellations_requester FOREIGN KEY (requested_by) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_cancellations_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_booking_cancellations_booking (booking_id),
    INDEX idx_booking_cancellations_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reschedule_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    previous_start DATETIME(6) NOT NULL,
    previous_end DATETIME(6) NOT NULL,
    new_start DATETIME(6) NOT NULL,
    new_end DATETIME(6) NOT NULL,
    previous_stylist_id BIGINT NOT NULL,
    new_stylist_id BIGINT NOT NULL,
    rescheduled_by BIGINT NOT NULL,
    reason VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_reschedule_history_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_reschedule_history_user FOREIGN KEY (rescheduled_by) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_reschedule_history_booking (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
