# SalonEase — Email (SMTP) Configuration & Testing Guide

## 1. How Email Works in SalonEase

SalonEase uses **Spring Mail (`JavaMailSender`)** with an outbox table (`email_notifications` in `V5`).

Key implementation files:
- `backend/src/main/java/com/salonease/notification/service/EmailService.java`
- `backend/src/main/java/com/salonease/notification/service/BookingNotificationService.java`
- `backend/src/main/java/com/salonease/notification/scheduler/PaymentAndNotificationScheduler.java`

### Behaviour When SMTP Is NOT Configured
Look closely at `EmailService.isSmtpConfigured()`:
- If `SMTP_HOST` is blank or `localhost`, **OR** `SMTP_USERNAME` is blank:
  - SalonEase does **not** crash registration, booking, or payment approval.
  - Instead, it inserts a row into `email_notifications` with `status = 'SKIPPED_NO_SMTP'` and `last_error = 'SMTP server not configured in current environment'`.
  - **Important**: A `SKIPPED_NO_SMTP` row means **no email was sent**. For OTP registration, OTP values are **never logged** or exposed in API responses, so you **must** configure real SMTP before testing customer self-registration in the UI.
- If SMTP fails during delivery, the notification is saved with `status = 'FAILED'` and retried by `PaymentAndNotificationScheduler.retryFailedEmails()` (note: automatic retries currently send a simplified body containing the email subject rather than re-rendering the full original HTML template).

---

## 2. Exact SMTP Environment Variables

From `backend/src/main/resources/application.yml` and `backend/.env.example`:
- `SMTP_HOST`
- `SMTP_PORT` (Spring Mail enables `auth: true` and `starttls.enable: true` for port `587`)
- `SMTP_USERNAME`
- `SMTP_PASSWORD`
- `SMTP_FROM`

---

## 3. Option A: Gmail with an App Password

1. Sign in to the Google Account you want to send from.
2. Enable **2-Step Verification** under *Google Account -> Security*.
3. Open **App passwords** (search "App passwords" in Google Account settings).
4. Create a new app password named `SalonEase` and copy the 16-character password (no spaces).
5. Put these values in `backend/.env`:
```properties
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your.salon.email@gmail.com
SMTP_PASSWORD=your16charapppassword
SMTP_FROM=your.salon.email@gmail.com
```

---

## 4. Option B: Brevo (Recommended for Dedicated Transactional Mail)

1. Create a free transactional email account at Brevo and verify your sender address/domain.
2. Go to **SMTP & API -> SMTP** to copy your SMTP login and SMTP key.
3. Put these values in `backend/.env`:
```properties
SMTP_HOST=smtp-relay.brevo.com
SMTP_PORT=587
SMTP_USERNAME=your-brevo-smtp-login
SMTP_PASSWORD=your-brevo-smtp-key
SMTP_FROM=no-reply@yourdomain.com
```

---

## 5. Testing Every Email Flow

After configuring `backend/.env` and restarting the backend:

1. **Registration OTP & Verification**:
   - Register a new customer at `http://localhost:5173/register` using a real inbox you can access.
   - Confirm you receive *"SalonEase — Verify Your Email Address"* with the 6-digit code.
   - Enter the code at `/verify-email` and verify `email_verified = 1` in `users`.
2. **Payment Submission & Admin Alert**:
   - Create a booking hold and submit a UTR on `/bookings/{id}/pay`.
   - Confirm customer receives `PAYMENT_SUBMISSION_RECEIVED` and `salon_settings.contact_email` receives `ADMIN_PENDING_PAYMENT_ALERT`.
3. **Payment Approval & Booking Confirmation**:
   - Approve the payment in `/admin/payments`.
   - Confirm customer receives `BOOKING_CONFIRMED` with stylist, appointment time, and remaining balance due.
4. **Payment Rejection**:
   - Reject a test payment in `/admin/payments`.
   - Confirm customer receives `PAYMENT_REJECTED` with the exact rejection reason.
5. **Balance Payment Receipt**:
   - Collect remaining balance as Staff/Admin -> confirm customer receives `BALANCE_PAYMENT_RECEIPT`.
6. **24-Hour & 2-Hour Appointment Reminders**:
   - `PaymentAndNotificationScheduler.sendAppointmentReminders()` runs every 5 minutes checking `CONFIRMED` bookings 23.5h–24.5h ahead (`24H`) and 1.5h–2.5h ahead (`2H`), deduplicated via `dedup_key`.
7. **Inspect Delivery Logs**:
   - View **Admin -> Email Logs** (`http://localhost:5173/admin/notifications`) or query MySQL:
     ```sql
     SELECT id, recipient_email, template_name, status, attempt_count, last_error, sent_at
     FROM email_notifications
     ORDER BY created_at DESC;
     ```
   - Confirm `status = 'SENT'` and `sent_at IS NOT NULL` (not `SKIPPED_NO_SMTP` or `FAILED`).
