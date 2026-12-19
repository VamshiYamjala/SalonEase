# SalonEase — MySQL Database & Flyway Setup Guide

## 1. MySQL 8 vs. XAMPP MariaDB Compatibility

- **Local Development Compatibility (Default `dev`)**: `application.yml` uses `mariadb-java-client` (`org.mariadb.jdbc.Driver` with `jdbc:mariadb://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:salonease}?sslMode=disable&timezone=UTC`), verified against **XAMPP MariaDB 10.4** (and compatible with MySQL servers locally).
- **Production Database (`prod`)**: `application-prod.yml` overrides the datasource to **MySQL 8** (`com.mysql.cj.jdbc.Driver` with `useSSL=true&requireSSL=true`).
- **Schema & Migrations**: The project uses **Spring Boot 3.2.12** with **Flyway 9.22.3** (`flyway-core` + `flyway-mysql`), InnoDB engine, `utf8mb4_unicode_ci`, `DATETIME(6)`, `DECIMAL(10,2)`.
- **Hibernate Validation**: `application.yml` sets `spring.jpa.hibernate.ddl-auto=validate`, meaning Hibernate **never** alters tables automatically — **Flyway** is the single source of truth for schema creation.

> [!IMPORTANT]
> Do **not** use H2 (`test` profile) for your real local or production database. H2 is only for automated tests and temporary previewing.

---

## 2. Starting MySQL on Windows

### Option A: Official MySQL 8 Windows Service
1. Press `Win + R`, type `services.msc`, press Enter.
2. Locate **MySQL80** -> Right-click -> **Start**.
3. Open **MySQL Workbench** or Command Prompt / PowerShell:
   ```powershell
   mysql -u root -p
   ```

### Option B: XAMPP Control Panel (MariaDB)
1. Open **XAMPP Control Panel**.
2. Click **Start** next to **MySQL** (ensure port `3306` turns green).
3. Open the MySQL shell in PowerShell:
   ```powershell
   & "C:\xampp\mysql\bin\mysql.exe" -u root -p
   ```
   *(If your XAMPP `root` user has no password, omit `-p`; if a password was set earlier, enter it when prompted.)*

---

## 3. Creating the Database & Dedicated User

Run the following SQL commands in MySQL Workbench or the `mysql` CLI:

```sql
-- 1. Create the SalonEase database
CREATE DATABASE IF NOT EXISTS salonease
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- 2. Create a dedicated application user (recommended instead of root)
CREATE USER IF NOT EXISTS 'salonease_app'@'localhost'
  IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';

-- 3. Grant required privileges on the salonease schema only
GRANT ALL PRIVILEGES ON salonease.* TO 'salonease_app'@'localhost';
FLUSH PRIVILEGES;
```

Update `backend/.env` with matching credentials:
```properties
MYSQL_HOST=localhost
MYSQL_PORT=3306
MYSQL_DATABASE=salonease
MYSQL_USERNAME=salonease_app
MYSQL_PASSWORD=REPLACE_WITH_STRONG_PASSWORD
```

---

## 4. Running Flyway Migrations

Flyway runs **automatically** on Spring Boot startup (`spring.flyway.enabled=true`, `locations: classpath:db/migration`).

Migration files applied in order:
1. `V1__init_auth_and_users.sql` — users, roles, OTPs, refresh tokens
2. `V2__init_service_catalog_and_staff.sql` — categories, services, staff profiles, specializations, schedules, leaves, `staff_day_locks`
3. `V3__init_bookings_and_home_service.sql` — service areas, bookings, service snapshots, status history, home-service addresses, cancellations, reschedules
4. `V4__init_payments_and_settings.sql` — payment settings, `payment_attempts`, `payment_verifications`, `payments`, `payment_audit_logs`, `refunds`
5. `V5__init_admin_notifications_and_engagement.sql` — salon settings, `email_notifications`, `admin_audit_logs`, reviews, coupons, loyalty
6. `V6__seed_reference_and_dev_data.sql` — roles, default salon & payment settings, 5 categories, 9 services, 4 Bengaluru service areas

Start the backend once `backend/.env` is ready:
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
.\mvnw.cmd spring-boot:run
```
Look for logs confirming:
```text
Successfully applied 6 migrations to schema `salonease`, now at version v6
Initialized JPA EntityManagerFactory for persistence unit 'default'
```

---

## 5. Verifying Tables & Seed Data in MySQL

Run these verification queries in MySQL Workbench or the `mysql` CLI:

```sql
USE salonease;

-- 1. Confirm Flyway migration history (should show versions 1..6 with success=1)
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;

-- 2. Confirm all 28 application tables + flyway_schema_history exist
SHOW TABLES;

-- 3. Verify reference & seed data from V6
SELECT * FROM roles;
SELECT id, name, display_order, active FROM service_categories ORDER BY display_order;
SELECT id, name, price, duration_minutes, buffer_minutes, home_service_available FROM services;
SELECT id, area_name, city, postal_code, base_charge, min_booking_amount, travel_buffer_minutes FROM service_areas;
SELECT id, merchant_upi_id, merchant_display_name, advance_percentage, minimum_advance_amount, hold_duration_minutes FROM salon_payment_settings;
SELECT id, salon_name, salon_timezone, opening_time, closing_time FROM salon_settings;

-- 4. Verify initial Admin user was created by AdminBootstrapRunner
SELECT u.id, u.full_name, u.email, u.email_verified, r.name AS role
FROM users u
JOIN user_roles ur ON ur.user_id = u.id
JOIN roles r ON r.id = ur.role_id
WHERE r.name = 'ADMIN';
```

### Expected Counts After First Startup
- `roles`: **3** (`CUSTOMER`, `STAFF`, `ADMIN`)
- `service_categories`: **5**
- `services`: **9**
- `service_areas`: **4**
- `salon_payment_settings`: **1** (default placeholder `configure-merchant@upi` — **must be updated in Admin Dashboard**)
- `salon_settings`: **1**
- `users` (`ADMIN`): **1** (if `SALONEASE_ADMIN_EMAIL` & `SALONEASE_ADMIN_PASSWORD` were set)
