# SalonEase — System Architecture

## 1. Architectural Style
SalonEase uses a **modular monolithic architecture** built with **Java 21 + Spring Boot 3.x**, **MySQL 8** (with **Flyway** schema migrations), and a **React + Vite + Tailwind CSS** single-page application.

Key principles:
- **Strict Separation of Concerns**: Controllers handle HTTP/validation/serialization; Services enforce business rules and transactions; Repositories manage JPA/SQL persistence; Entities are never exposed directly in REST responses.
- **Backend as Single Source of Truth**: All prices, service durations, buffers, home-service charges, 20% advance amounts, slot availability, and status transitions are calculated and enforced on the server.
- **Fail-Closed Security**: JWT authentication (short-lived access token + HttpOnly cookie refresh token rotation), BCrypt password hashing, RBAC (`CUSTOMER`, `STAFF`, `ADMIN`), ownership enforcement, and rate limiting.
- **Manual UPI Payment Integrity**: QR codes and customer-submitted UTRs never auto-confirm bookings. Bookings transition to `CONFIRMED` only after an administrator manually verifies the credited amount and executes an idempotent approval.

---

## 2. System Architecture Diagram

```mermaid
flowchart LR
    subgraph Client["Frontend (React + Vite + Tailwind)"]
        UI["Customer / Staff / Admin UI"]
        Ctx["Auth & Booking Context"]
        Api["Axios Client"]
        UI --> Ctx --> Api
    end

    subgraph Backend["Backend (Spring Boot 3.x Modular Monolith)"]
        Sec["Spring Security + JWT + Rate Limiter"]
        Ctrl["REST Controllers (Bean Validation)"]
        Svc["Transactional Services"]
        Lock["Staff/Day Pessimistic Locking"]
        QR["ZXing UPI QR Generator"]
        Mail["After-Commit / Outbox Email Retry"]
        Sched["Schedulers (Hold Expiry, Reminders, Escalation)"]

        Ctrl --> Sec
        Ctrl --> Svc
        Svc --> Lock
        Svc --> QR
        Svc --> Mail
        Sched --> Svc
    end

    subgraph Storage["Persistence & Infrastructure"]
        DB[("MySQL 8 + Flyway")]
        FS["Local / Object Evidence Storage"]
        SMTP["SMTP Server"]
    end

    Api -->|"REST / JSON + HttpOnly Cookie"| Ctrl
    Svc -->|"JPA / JDBC"| DB
    Svc -->|"Safe Upload"| FS
    Mail -->|"JavaMailSender"| SMTP
```

---

## 3. Backend Module Boundaries (`com.salonease`)

| Package | Responsibility |
|---|---|
| `config` | CORS, OpenAPI/Swagger, JPA auditing, Async/Scheduling configuration |
| `security` | JWT provider, security filter chain, RBAC, rate limiting, cookie utilities |
| `common` | Standard `ApiResponse<T>`, `BaseEntity`, pagination helpers, health check |
| `exception` | Domain exceptions and centralized `@RestControllerAdvice` |
| `auth` | Registration, email OTP verification, login, refresh token rotation, admin bootstrap |
| `user` | User account profiles and role lookup |
| `servicecatalog` | Service categories, services, pricing, durations, buffers |
| `staff` | Stylist profiles, specializations, working schedules, leave dates |
| `schedule` | Availability calculation, buffer/travel aggregation, `staff_day_locks` serialization |
| `booking` | 5-minute slot hold, atomic booking creation, service snapshots, reschedule, cancellation, hold expiry scheduler |
| `payment` | Salon payment settings, 20% advance calculation, ZXing QR generation, UTR submission, evidence storage, manual admin verification, balance payments, receipts, audit logs |
| `homeservice` | Serviceable areas, charges, travel buffers, booking address snapshots |
| `notification` | `email_notifications` outbox table, HTML templates, after-commit dispatch, retry & reminder schedulers |
| `review` | Post-completion customer reviews |
| `coupon` | Promo codes and discount rules |
| `report` | Admin analytics (revenue, collections, bookings, popular services, staff performance) |

---

## 4. Concurrency & Double-Booking Protection Strategy

```mermaid
sequenceDiagram
    participant C1 as Customer A
    participant C2 as Customer B
    participant API as BookingService (@Transactional)
    participant Lock as staff_day_locks (InnoDB)
    participant DB as bookings

    par Competing Requests for Stylist S on Date D
        C1->>API: POST /api/bookings/hold
        C2->>API: POST /api/bookings/hold
    end

    API->>Lock: SELECT ... FOR UPDATE (staff_id=S, lock_date=D)
    Note over Lock: Thread A acquires row lock; Thread B waits
    API->>DB: Check schedules, leaves, active bookings & active holds
    DB-->>API: Slot Free
    API->>DB: Insert booking (PAYMENT_REQUIRED, hold_expires_at = now + 5m)
    API-->>C1: 201 Created (Hold ID, expiresAt)
    Note over Lock: Transaction A commits & releases lock

    Lock-->>API: Thread B acquires row lock
    API->>DB: Re-check active bookings & active holds
    DB-->>API: Overlap detected with Thread A's hold
    API-->>C2: 409 Conflict (Slot already reserved)
```

---

## 5. Customer Booking Flow

```mermaid
flowchart TD
    A["Browse Services & Select 1+ Services"] --> B["Choose Salon or Home Service"]
    B -->|"Home Service"| C["Enter Address & Validate Service Area"]
    B -->|"Salon"| D["Select Stylist or Auto-Assign"]
    C --> D
    D --> E["Pick Date & Available Interval"]
    E --> F["Request 5-Min Hold (Server Locks & Calculates 20% Advance)"]
    F --> G["Generate Unique Payment Attempt + ZXing UPI QR"]
    G --> H{"Paid & UTR Submitted < 5m?"}
    H -->|"No"| I["Hold Expiry Scheduler Marks EXPIRED & Releases Slot"]
    H -->|"Yes"| J["Status -> PAYMENT_SUBMITTED / Attempt -> UNDER_REVIEW (Slot Preserved)"]
    J --> K{"Admin Manual Verification"}
    K -->|"Approved (Idempotent)"| L["Status -> CONFIRMED + Confirmation Email"]
    K -->|"Rejected"| M["Record Reason + Notify Customer + Retry if Permitted"]
    L --> N["Service Completed (IN_PROGRESS -> COMPLETED)"]
    N --> O["Collect Remaining Balance + Generate Receipt + Review"]
```

---

## 6. Manual UPI Payment Verification Flow

```mermaid
flowchart LR
    U["Customer Pays via UPI App"] --> S["Submits UTR + Optional Screenshot"]
    S --> V1["Backend Validates Format, Ownership, Uniqueness"]
    V1 --> UR["PaymentAttempt = UNDER_REVIEW; Booking = PAYMENT_SUBMITTED"]
    UR --> AD["Admin Inspects Dashboard & Actual Bank/UPI Statement"]
    AD -->|"Match Found"| AP["POST /approve: Lock Attempt -> Verify Unique UTR -> Create Advance Payment -> Mark CONFIRMED"]
    AD -->|"No Match / Mismatch"| RJ["POST /reject: Save Reason -> Mark REJECTED -> Notify Customer"]
    AP --> EM["After-Commit Confirmation Email"]
```
