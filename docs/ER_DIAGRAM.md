# SalonEase — Database ER Diagram & Schema Design

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned
    users ||--o{ email_otps : receives
    users ||--o{ refresh_tokens : owns
    users ||--o| staff_profiles : extends
    users ||--o{ bookings : books
    users ||--o| customer_loyalty : earns

    service_categories ||--o{ services : groups
    staff_profiles ||--o{ staff_services : performs
    services ||--o{ staff_services : assigned_to
    staff_profiles ||--o{ staff_schedules : works
    staff_profiles ||--o{ staff_leaves : takes
    staff_profiles ||--o{ staff_day_locks : serializes

    service_areas ||--o{ bookings : serves
    staff_profiles ||--o{ bookings : assigned
    bookings ||--|{ booking_services : contains
    services ||--o{ booking_services : snapshot_of
    bookings ||--o{ booking_status_history : tracks
    bookings ||--o| home_service_addresses : delivered_to
    bookings ||--o{ booking_cancellations : requests
    bookings ||--o{ reschedule_history : reschedules

    bookings ||--o{ payment_attempts : initiates
    payment_attempts ||--o| payment_verifications : reviewed_by
    bookings ||--o{ payments : settles
    payment_attempts ||--o| payments : produces
    bookings ||--o{ payment_audit_logs : audits
    booking_cancellations ||--o{ refunds : triggers

    bookings ||--o{ email_notifications : notifies
    bookings ||--o| reviews : receives
```

---

## 2. Schema Highlights & Integrity Constraints

- **Money Precision**: All monetary amounts use `DECIMAL(10,2)`. Percentages use `DECIMAL(5,2)`.
- **UTC Storage**: Timestamps use `DATETIME(6)` stored in UTC, converted to `salon_settings.salon_timezone` on display.
- **Concurrency Locking**: `staff_day_locks` enforces `UNIQUE (staff_id, lock_date)` so concurrent transactions serialize on a single InnoDB row lock via `SELECT ... FOR UPDATE`.
- **Snapshot Integrity**: `booking_services` stores `service_name_snapshot`, `unit_price_snapshot`, `duration_snapshot`, and `buffer_snapshot`; `home_service_addresses` stores `fee_snapshot` and `travel_buffer_snapshot`; `payment_attempts` stores `merchant_upi_id_snapshot` and `merchant_name_snapshot`.
- **Duplicate UTR Protection**: `payment_attempts.normalized_transaction_reference` has a `UNIQUE` constraint (nullable until submitted; MySQL allows multiple `NULL`s while rejecting duplicate non-null UTRs).
- **Single Verified Advance**: `payments` enforces uniqueness for `(booking_id, payment_type)` when a verified advance is recorded via transactional locking + dedicated unique guard column `advance_booking_guard` (`UNIQUE` nullable column populated with `booking_id` only for `ADVANCE` payments).
- **Notification Idempotency**: `email_notifications.dedup_key` has a `UNIQUE` constraint to prevent duplicate reminder or confirmation sends across retries.
