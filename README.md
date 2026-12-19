# SalonEase — Full-Stack Salon Appointment Booking & Management System

## 1. Project Introduction
**SalonEase** is a production-minded, modular monolithic full-stack salon appointment booking and management platform built with **React + Vite + Tailwind CSS**, **Java 21 + Spring Boot 3.x**, and **MySQL 8** (Flyway-managed). It supports salon and home-service bookings, concurrency-safe slot holds, and an E-Canteen-inspired **manual UPI 20% advance payment verification workflow** with dynamic ZXing QR generation.

---

## 2. Core Features (Roadmap & Progress)
- [x] **Phase 1 & 2**: Project foundation, modular architecture, MySQL/Flyway schema (`V1`–`V6`), health verification, React + Tailwind shell
- [x] **Phase 3**: JWT authentication, HttpOnly refresh token rotation, email OTP verification, RBAC (`CUSTOMER`, `STAFF`, `ADMIN`), admin bootstrap
- [x] **Phase 4**: Service catalog, categories, staff profiles, specializations, working schedules, leave management
- [x] **Phase 5**: Availability engine, buffer & travel duration calculation, `staff_day_locks` double-booking protection
- [x] **Phase 6**: 5-minute temporary slot hold, atomic booking creation, service snapshots, expiry scheduler
- [x] **Phase 7**: Manual UPI 20% advance calculation, ZXing QR generation, UTR submission & safe magic-byte evidence upload
- [x] **Phase 8**: Admin manual payment verification, idempotent approval, rejection & audit logs
- [x] **Phase 9**: Transactional outbox email notifications, 24h & 2h reminders, retries
- [x] **Phase 10**: Home-service areas, fees, travel buffers, address snapshots
- [x] **Phase 11–13**: Customer/Staff/Admin dashboards, balance collection, receipts, cancellation/refund policy, rescheduling, reviews, Recharts analytics
- [x] **Phase 14–15**: Unit, integration, concurrency, idempotency, and frontend tests, plus production Maven JAR and Vite builds

---

## 3. Technology Stack
- **Frontend**: React, Vite, JavaScript (ES6+), Tailwind CSS, React Router, Axios, React Context API, React Hook Form, Zod, Lucide React, Recharts, Vitest, React Testing Library
- **Backend**: Java 21, Spring Boot 3.x, Spring Web, Spring Security, JWT (`jjwt`), Spring Data JPA, Hibernate, Bean Validation, Spring Mail, Maven, ZXing, Flyway, Springdoc OpenAPI
- **Database**: MySQL 8 (compatible with MariaDB 10.4+ during local development)

---

## 4. Setup & Operations Documentation
- **Complete Windows Install Guide**: [docs/SETUP_GUIDE.md](docs/SETUP_GUIDE.md)
- **Environment Variables Reference**: [docs/ENVIRONMENT_CONFIGURATION.md](docs/ENVIRONMENT_CONFIGURATION.md)
- **MySQL & Flyway Database Setup**: [docs/DATABASE_SETUP.md](docs/DATABASE_SETUP.md)
- **SMTP Email Configuration**: [docs/EMAIL_CONFIGURATION.md](docs/EMAIL_CONFIGURATION.md)
- **First Admin & Salon Business Setup**: [docs/SALON_ADMIN_SETUP.md](docs/SALON_ADMIN_SETUP.md)
- **23-Point Local Testing Checklist**: [docs/LOCAL_TESTING_CHECKLIST.md](docs/LOCAL_TESTING_CHECKLIST.md)
- **Production Deployment Guide**: [docs/PRODUCTION_DEPLOYMENT.md](docs/PRODUCTION_DEPLOYMENT.md)
- **Architecture, ER Diagram & API Spec**: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/ER_DIAGRAM.md](docs/ER_DIAGRAM.md), [docs/API_SPEC.md](docs/API_SPEC.md)

---

## 5. Frontend Setup (Windows PowerShell)
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\frontend
Copy-Item .env.example .env
npm install
npm run dev
```
Default dev URL: `http://localhost:5173`

---

## 6. Backend Setup (Windows PowerShell)
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
Copy-Item .env.example .env
# Edit .env with your MariaDB/MySQL password, a random JWT_SECRET (32+ bytes), SMTP settings, and initial admin credentials
.\mvnw.cmd spring-boot:run
```
Default backend URL: `http://localhost:8080`
Health endpoint: `http://localhost:8080/api/public/health`
Swagger UI: `http://localhost:8080/swagger-ui.html`

---

## 7. MySQL Setup
Create the database and user (if needed):
```sql
CREATE DATABASE IF NOT EXISTS salonease CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Update `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USERNAME`, and `MYSQL_PASSWORD` in `backend/.env`.

---

## 8. Environment Variables
See `backend/.env.example` and `frontend/.env.example` for all required variables (`MYSQL_*`, `JWT_*`, `SMTP_*`, `SALONEASE_ADMIN_*`, `FRONTEND_URL`, `SALON_TIMEZONE`, `FILE_UPLOAD_LOCATION`).

---

## 9. Flyway Migration Instructions
Migrations live under `backend/src/main/resources/db/migration/` (`V1__...` through `V6__...`). Flyway runs automatically on application startup (`spring.flyway.enabled=true`). Hibernate DDL is set to `validate` (`spring.jpa.hibernate.ddl-auto=validate`) so schema drift is caught immediately.

---

## 10. Admin Bootstrap Instructions
Public admin registration is disabled. Configure `SALONEASE_ADMIN_EMAIL`, `SALONEASE_ADMIN_PASSWORD`, and `SALONEASE_ADMIN_NAME` via environment variables before running the application in Phase 3+.

---

## 11. Email SMTP Configuration
Configure `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, and `SMTP_FROM` in `backend/.env`. Email notifications are persisted in `email_notifications` and dispatched safely without rolling back verified bookings.

---

## 12. UPI Payment Configuration
Merchant UPI ID, display name, advance percentage (default `20.00%`), minimum advance, review escalation threshold (`30` minutes), and retry rules are stored in `salon_payment_settings` and managed by `ADMIN` in the dashboard.

---

## 13. Manual Payment Verification Workflow
1. Backend generates a unique `payment_attempts` record and ZXing `upi://pay?...` QR code for the exact 20% advance.
2. Customer pays using a UPI app and submits the UTR/transaction reference (plus optional screenshot).
3. Booking enters `PAYMENT_SUBMITTED` and the slot is preserved during manual review.
4. Admin compares the UTR and amount against actual bank/UPI credits and performs an idempotent approval (`CONFIRMED`) or rejection (`REJECTED`).

---

## 14. API Documentation
- Summary specification: [docs/API_SPEC.md](docs/API_SPEC.md)
- Interactive OpenAPI UI (when backend runs): `http://localhost:8080/swagger-ui.html`

---

## 15. Testing Instructions (Windows PowerShell)
### Backend
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
.\mvnw.cmd test
```
### Frontend
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\frontend
npm test
```

---

## 16. Build Instructions (Windows PowerShell)
### Backend
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
.\mvnw.cmd clean package
```
### Frontend
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\frontend
npm run build
```

---

## 17. Deployment Instructions
Run with `--spring.profiles.active=prod` and provide all secrets through environment variables. Serve `frontend/dist` behind Nginx/reverse proxy forwarding `/api` to Spring Boot on `:8080`.

---

## 18. Security Notes
- Passwords hashed with BCrypt; JWT secrets and SMTP credentials injected strictly via environment variables.
- Never trust client-supplied prices, statuses, roles, or merchant UPI IDs.
- Unique constraint on `normalized_transaction_reference` blocks duplicate UTR reuse.

---

## 19. Known Limitations
- Manual UPI verification relies on human admin inspection of actual bank/UPI statements; SalonEase does not claim automatic bank verification without a payment gateway integration.

---

## 20. Future Enhancements
- Automated payment gateway webhook adapter alongside manual UPI.
- SMS/WhatsApp reminders.
- Multi-branch salon support.
