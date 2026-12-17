-- V5: Salon settings, email notification outbox, admin audit logs, reviews, coupons, loyalty

CREATE TABLE salon_settings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    salon_name VARCHAR(120) NOT NULL,
    salon_timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    contact_email VARCHAR(190) NOT NULL,
    contact_phone VARCHAR(30) NOT NULL,
    address VARCHAR(500) NOT NULL,
    opening_time TIME NOT NULL DEFAULT '09:00:00',
    closing_time TIME NOT NULL DEFAULT '21:00:00',
    slot_interval_minutes INT NOT NULL DEFAULT 15,
    min_cancellation_notice_hours INT NOT NULL DEFAULT 6,
    default_refund_percentage DECIMAL(5, 2) NOT NULL DEFAULT 100.00,
    cancellation_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    advance_refundable BOOLEAN NOT NULL DEFAULT TRUE,
    allow_reschedule_hours_before INT NOT NULL DEFAULT 4,
    max_reschedules_per_booking INT NOT NULL DEFAULT 2,
    late_cancellation_policy TEXT NULL,
    no_show_policy TEXT NULL,
    home_service_cancellation_policy TEXT NULL,
    updated_by BIGINT NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_salon_settings_updater FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE email_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient_email VARCHAR(190) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    template_name VARCHAR(80) NOT NULL,
    payload_json TEXT NULL,
    related_booking_id BIGINT NULL,
    related_payment_attempt_id BIGINT NULL,
    dedup_key VARCHAR(160) NULL,
    status VARCHAR(30) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    next_retry_at DATETIME(6) NULL,
    last_error TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    sent_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_email_notifications_dedup (dedup_key),
    CONSTRAINT fk_email_notifications_booking FOREIGN KEY (related_booking_id) REFERENCES bookings (id) ON DELETE SET NULL,
    CONSTRAINT fk_email_notifications_attempt FOREIGN KEY (related_payment_attempt_id) REFERENCES payment_attempts (id) ON DELETE SET NULL,
    INDEX idx_email_notifications_status_retry (status, next_retry_at),
    INDEX idx_email_notifications_booking (related_booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admin_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    admin_id BIGINT NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    details TEXT NULL,
    ip_address VARCHAR(64) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_admin_audit_logs_admin FOREIGN KEY (admin_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_admin_audit_logs_entity (entity_type, entity_id),
    INDEX idx_admin_audit_logs_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    stylist_id BIGINT NOT NULL,
    rating TINYINT NOT NULL,
    comment TEXT NULL,
    approved BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_reviews_booking (booking_id),
    CONSTRAINT fk_reviews_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_customer FOREIGN KEY (customer_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_reviews_stylist FOREIGN KEY (stylist_id) REFERENCES staff_profiles (id) ON DELETE RESTRICT,
    INDEX idx_reviews_stylist_approved (stylist_id, approved)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE coupons (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    discount_type VARCHAR(20) NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    min_order_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    max_discount_amount DECIMAL(10, 2) NULL,
    valid_from DATETIME(6) NOT NULL,
    valid_until DATETIME(6) NOT NULL,
    usage_limit INT NULL,
    used_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_coupons_code (code),
    INDEX idx_coupons_active_dates (active, valid_from, valid_until)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE customer_loyalty (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    points_balance INT NOT NULL DEFAULT 0,
    lifetime_points INT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_loyalty_user (user_id),
    CONSTRAINT fk_customer_loyalty_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
