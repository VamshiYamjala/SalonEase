-- V6: Reference roles, default settings, sample service categories, services, and serviceable areas
-- Note: Admin user credentials are NOT seeded here; they are provisioned via environment-configured bootstrap.

INSERT INTO roles (name, description) VALUES
    ('CUSTOMER', 'Salon customer able to browse, book, pay advance, and manage own appointments'),
    ('STAFF', 'Stylist able to view assigned appointments, update service progress, and record balances'),
    ('ADMIN', 'Salon owner/administrator with full management and payment verification privileges');

INSERT INTO salon_settings (
    salon_name,
    salon_timezone,
    contact_email,
    contact_phone,
    address,
    opening_time,
    closing_time,
    slot_interval_minutes,
    min_cancellation_notice_hours,
    default_refund_percentage,
    cancellation_fee,
    advance_refundable,
    allow_reschedule_hours_before,
    max_reschedules_per_booking,
    late_cancellation_policy,
    no_show_policy,
    home_service_cancellation_policy
) VALUES (
    'SalonEase Studio',
    'Asia/Kolkata',
    'concierge@salonease.local',
    '+91 80 4123 9000',
    '12th Main Road, Indiranagar, Bengaluru 560038',
    '09:00:00',
    '21:00:00',
    15,
    6,
    100.00,
    0.00,
    TRUE,
    4,
    2,
    'Cancellations within 6 hours of the appointment forfeit the 20% advance unless waived by admin.',
    'No-show appointments are marked NON_REFUNDABLE and forfeit the advance deposit.',
    'Home-service cancellations within 6 hours may deduct travel preparation costs per admin review.'
);

INSERT INTO salon_payment_settings (
    merchant_upi_id,
    merchant_display_name,
    advance_percentage,
    minimum_advance_amount,
    payment_instructions,
    review_escalation_minutes,
    max_payment_retries,
    hold_duration_minutes,
    active
) VALUES (
    'configure-merchant@upi',
    'SalonEase Studio',
    20.00,
    50.00,
    'Scan the unique QR code using any UPI app (GPay, PhonePe, Paytm, BHIM) and submit your 12-digit UTR / transaction reference before the 5-minute hold expires.',
    30,
    3,
    5,
    TRUE
);

INSERT INTO service_categories (name, slug, description, display_order, active) VALUES
    ('Hair Care & Styling', 'hair-care', 'Precision cuts, blowouts, nourishing hair spas, and dimensional coloring.', 1, TRUE),
    ('Skin & Facial Rituals', 'skin-facial', 'Clinical and botanical facials, cleanups, and glow therapies.', 2, TRUE),
    ('Nail Studio', 'nail-studio', 'Classic and spa manicures and pedicures with cuticle care.', 3, TRUE),
    ('Men''s Grooming', 'mens-grooming', 'Beard sculpting, hot-towel shaves, and tailored men''s cuts.', 4, TRUE),
    ('Bridal & Occasion', 'bridal-occasion', 'Bespoke bridal makeup and event styling.', 5, TRUE);

INSERT INTO services (category_id, name, slug, description, price, duration_minutes, buffer_minutes, home_service_available, active) VALUES
    ((SELECT id FROM service_categories WHERE slug = 'hair-care'), 'Signature Haircut & Finish', 'signature-haircut', 'Consultation, precision cut, wash, and signature blow-dry.', 450.00, 45, 10, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'hair-care'), 'Deep Nourishing Hair Spa', 'hair-spa', 'Aromatic scalp massage, steam infusion, and keratin conditioning mask.', 750.00, 60, 10, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'hair-care'), 'Global Hair Coloring', 'hair-coloring', 'Ammonia-free rich color application with post-color gloss seal.', 2400.00, 120, 15, FALSE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'skin-facial'), 'Radiance Botanical Facial', 'radiance-facial', 'Deep cleanse, enzymatic exfoliation, lymphatic massage, and hydrating mask.', 1400.00, 60, 10, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'skin-facial'), 'Express Detox Cleanup', 'express-cleanup', 'Gentle pore purification, steam, extraction, and soothing toner.', 650.00, 35, 10, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'nail-studio'), 'Classic Gel Manicure', 'classic-manicure', 'Nail shaping, cuticle care, hand massage, and polish.', 550.00, 40, 10, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'nail-studio'), 'Spa Rose Pedicure', 'spa-pedicure', 'Warm rose-salt soak, heel smoothing, scrub, and foot massage.', 800.00, 50, 10, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'mens-grooming'), 'Beard Styling & Hot Towel', 'beard-styling', 'Precision beard trim, razor line-up, and calming essential-oil towel.', 350.00, 30, 5, TRUE, TRUE),
    ((SELECT id FROM service_categories WHERE slug = 'bridal-occasion'), 'Bridal Makeup Artistry', 'bridal-makeup', 'HD/airbrush bridal look with lash application and draping assistance.', 8500.00, 150, 20, TRUE, TRUE);

INSERT INTO service_areas (area_name, city, postal_code, base_charge, min_booking_amount, travel_buffer_minutes, active) VALUES
    ('Indiranagar', 'Bengaluru', '560038', 150.00, 600.00, 20, TRUE),
    ('Koramangala', 'Bengaluru', '560034', 200.00, 750.00, 30, TRUE),
    ('Jayanagar', 'Bengaluru', '560011', 250.00, 900.00, 35, TRUE),
    ('Whitefield', 'Bengaluru', '560066', 350.00, 1200.00, 45, TRUE);
