-- V4: Salon payment settings, payment attempts, manual verifications, payments ledger, audit logs, refunds

CREATE TABLE salon_payment_settings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    merchant_upi_id VARCHAR(120) NOT NULL,
    merchant_display_name VARCHAR(120) NOT NULL,
    advance_percentage DECIMAL(5, 2) NOT NULL DEFAULT 20.00,
    minimum_advance_amount DECIMAL(10, 2) NOT NULL DEFAULT 50.00,
    payment_instructions TEXT NULL,
    review_escalation_minutes INT NOT NULL DEFAULT 30,
    max_payment_retries INT NOT NULL DEFAULT 3,
    hold_duration_minutes INT NOT NULL DEFAULT 5,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by BIGINT NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_settings_updater FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    attempt_reference VARCHAR(60) NOT NULL,
    merchant_upi_id_snapshot VARCHAR(120) NOT NULL,
    merchant_name_snapshot VARCHAR(120) NOT NULL,
    expected_amount DECIMAL(10, 2) NOT NULL,
    upi_uri VARCHAR(600) NOT NULL,
    transaction_reference VARCHAR(120) NULL,
    normalized_transaction_reference VARCHAR(120) NULL,
    customer_paid_at DATETIME(6) NULL,
    submitted_at DATETIME(6) NULL,
    expires_at DATETIME(6) NOT NULL,
    status VARCHAR(30) NOT NULL,
    evidence_path VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_attempts_ref (attempt_reference),
    UNIQUE KEY uk_payment_attempts_norm_utr (normalized_transaction_reference),
    CONSTRAINT fk_payment_attempts_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE,
    INDEX idx_payment_attempts_booking (booking_id),
    INDEX idx_payment_attempts_status (status),
    INDEX idx_payment_attempts_status_submitted (status, submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_verifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payment_attempt_id BIGINT NOT NULL,
    admin_id BIGINT NOT NULL,
    decision VARCHAR(30) NOT NULL,
    expected_amount DECIMAL(10, 2) NOT NULL,
    actual_credited_amount DECIMAL(10, 2) NULL,
    verification_notes VARCHAR(500) NULL,
    rejection_reason VARCHAR(120) NULL,
    verified_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_verifications_attempt (payment_attempt_id),
    CONSTRAINT fk_payment_verifications_attempt FOREIGN KEY (payment_attempt_id) REFERENCES payment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_verifications_admin FOREIGN KEY (admin_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_payment_verifications_admin (admin_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    payment_attempt_id BIGINT NULL,
    advance_booking_guard BIGINT NULL,
    payment_type VARCHAR(20) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    method VARCHAR(30) NOT NULL,
    transaction_reference VARCHAR(120) NULL,
    status VARCHAR(30) NOT NULL,
    receipt_number VARCHAR(60) NOT NULL,
    received_at DATETIME(6) NOT NULL,
    received_by BIGINT NULL,
    notes VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payments_receipt_number (receipt_number),
    UNIQUE KEY uk_payments_advance_guard (advance_booking_guard),
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_attempt FOREIGN KEY (payment_attempt_id) REFERENCES payment_attempts (id) ON DELETE SET NULL,
    CONSTRAINT fk_payments_receiver FOREIGN KEY (received_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_payments_booking (booking_id),
    INDEX idx_payments_type_status (payment_type, status),
    INDEX idx_payments_received_at (received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NULL,
    payment_attempt_id BIGINT NULL,
    payment_id BIGINT NULL,
    actor_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    details TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_audit_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE SET NULL,
    CONSTRAINT fk_payment_audit_attempt FOREIGN KEY (payment_attempt_id) REFERENCES payment_attempts (id) ON DELETE SET NULL,
    CONSTRAINT fk_payment_audit_payment FOREIGN KEY (payment_id) REFERENCES payments (id) ON DELETE SET NULL,
    CONSTRAINT fk_payment_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_payment_audit_booking (booking_id),
    INDEX idx_payment_audit_attempt (payment_attempt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refunds (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cancellation_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    payment_id BIGINT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    external_refund_reference VARCHAR(120) NULL,
    method VARCHAR(30) NULL,
    processed_by BIGINT NULL,
    processed_at DATETIME(6) NULL,
    notes VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_refunds_cancellation FOREIGN KEY (cancellation_id) REFERENCES booking_cancellations (id) ON DELETE RESTRICT,
    CONSTRAINT fk_refunds_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_refunds_payment FOREIGN KEY (payment_id) REFERENCES payments (id) ON DELETE SET NULL,
    CONSTRAINT fk_refunds_processor FOREIGN KEY (processed_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_refunds_booking (booking_id),
    INDEX idx_refunds_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
