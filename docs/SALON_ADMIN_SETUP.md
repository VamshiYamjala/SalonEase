# SalonEase — First Admin Bootstrap & Salon Dashboard Setup

## 1. How the First Administrator Is Created

Public admin registration does **not** exist in SalonEase. The first `ADMIN` account is provisioned automatically at application startup by `AdminBootstrapRunner.java` (`backend/src/main/java/com/salonease/auth/service/AdminBootstrapRunner.java`).

### Exact Variables Read
- `SALONEASE_ADMIN_NAME` (`salonease.admin-bootstrap.name`)
- `SALONEASE_ADMIN_EMAIL` (`salonease.admin-bootstrap.email`)
- `SALONEASE_ADMIN_PHONE` (`salonease.admin-bootstrap.phone`)
- `SALONEASE_ADMIN_PASSWORD` (`salonease.admin-bootstrap.password`)

### How It Behaves
1. On startup, if `SALONEASE_ADMIN_EMAIL` and `SALONEASE_ADMIN_PASSWORD` are both non-blank, `AdminBootstrapRunner` checks `users` for that email.
2. If not present, it inserts the user with role `ADMIN`, `email_verified = true`, `active = true`, and a **BCrypt** hash of `SALONEASE_ADMIN_PASSWORD` (passwords are never logged).
3. If an account with that email already exists, bootstrap is a safe no-op.

### First Sign-In
1. Open `http://localhost:5173/admin/login`.
2. Sign in with `SALONEASE_ADMIN_EMAIL` and `SALONEASE_ADMIN_PASSWORD`.
3. You will be redirected to `http://localhost:5173/admin`.

### Disabling Bootstrap & Changing Password (Important!)
- **How to disable bootstrap after initial creation**: Remove or leave blank `SALONEASE_ADMIN_PASSWORD=` in `backend/.env` after your first successful startup/login, then restart the backend. Without a non-blank password, `AdminBootstrapRunner` skips execution completely.
- **Important current limitation on password changes**: The current implementation does **not** include a self-service `POST /api/auth/change-password` endpoint or UI form in `ProfilePage.jsx`. Therefore, choose a strong, production-grade `SALONEASE_ADMIN_PASSWORD` up front before your first bootstrap run (and never reuse preview passwords).

---

## 2. Mandatory Admin Dashboard Setup Checklist

After logging into `http://localhost:5173/admin`, configure the following sections before opening bookings to real customers:

### A. UPI Payment Settings (`http://localhost:5173/admin/settings`)
In the **Merchant UPI & Advance Rules** card:
1. **Merchant UPI ID**: Replace the placeholder `configure-merchant@upi` with your **real salon UPI ID** (e.g., `yoursalon@okaxis` or `yoursalon@ybl`).
2. **Merchant Display Name**: Enter your business/merchant name as shown in UPI apps.
3. **Advance %**: Default is `20.00` (20%).
4. **Min Advance (₹)**: Default is `50.00`.
5. **Hold (mins)**: Default is `5` minutes for initial unpaid slot holds.
6. **Retries**: Default `3` allowed payment attempts.
7. **Escalation (m)**: Default `30` minutes before pending manual reviews show an overdue warning badge & escalation alert.
8. Click **Save UPI Settings**.

> [!WARNING]
> **Critical Payment Security Reminder**: The generated UPI QR code is **only a payment instruction**. Scanning the QR, submitting a UTR, or uploading a screenshot does **not** prove payment. Always verify the actual credited transaction and amount in your salon's bank/UPI statement before clicking **Approve Payment**.

### B. Salon Information & Cancellation/Refund Policy (`http://localhost:5173/admin/settings`)
In the **Cancellation & Refund Policy** card (UI currently exposes):
- **Salon Name**
- **Timezone** (e.g., `Asia/Kolkata`)
- **Cancel Notice (h)** (hours before appointment eligible for refund, default `6`)
- **Refund %** (default `100.00%` of verified advance)
- **Cancel Fee (₹)** (fixed deduction from refund, default `0.00`)
- **Advance refundable** checkbox

> [!NOTE]
> **Fields Currently Editable Only via API (`PUT /api/admin/settings`) or SQL**:
> While the backend `AdminSettingsController` and `salon_settings` table support editing `contactEmail` (used as the admin alert email recipient!), `contactPhone`, `address`, `openingTime`, `closingTime`, `slotIntervalMinutes`, `allowRescheduleHoursBefore`, `maxReschedulesPerBooking`, `lateCancellationPolicy`, `noShowPolicy`, and `homeServiceCancellationPolicy`, `AdminSettingsPage.jsx` currently renders input fields for a subset of those fields (`salonName`, `salonTimezone`, `minCancellationNoticeHours`, `defaultRefundPercentage`, `cancellationFee`, `advanceRefundable`) while preserving the rest. Update `contactEmail`, `address`, and `openingTime`/`closingTime` via `PUT /api/admin/settings` (Swagger/Postman) or SQL if you need custom values beyond `V6` defaults.

### C. Services & Categories (`http://localhost:5173/admin/services`)
`V6` seeds 5 categories and 9 services. Review, edit, deactivate, or add:
- **Category**, **Service Name**, **Description**, **Price (₹)**, **Duration (m)**, **Buffer (m)**, and **Available for Home Service** checkbox.
- *Current UI limitation*: `ServiceRequest` supports `imageUrl` and `advancePercentageOverride` via the API (`POST/PUT /api/admin/services`), while `AdminServicesPage.jsx` does not currently render text inputs for `imageUrl` or `advancePercentageOverride`.

### D. Staff & Schedules (`http://localhost:5173/admin/staff`)
`V6` does **not** seed any staff accounts — you **must** create at least one stylist before customers can book!
1. Fill out **Add Stylist**: Full Name, Display Name, Work Email, Phone, Initial Password, Title, Experience (yrs).
2. Check **Service Specializations** so the stylist is qualified for the services they perform.
3. Click **Schedule & Leaves** on the newly created stylist to adjust Mon–Sun working days and opening/closing hours (defaults to Mon–Sat `09:00`–`20:00` with `13:00`–`14:00` break; Sunday off).
4. Add **Scheduled Leaves** for holidays or time off.
- *Current UI limitation*: Updating an existing stylist's profile or deactivating a stylist is supported on the backend (`PUT /api/admin/staff/{id}`), though `AdminStaffPage.jsx` currently provides creation + schedule/leave editing without an inline profile-edit button.

### E. Home-Service Areas (`http://localhost:5173/admin/home-service`)
`V6` seeds 4 Bengaluru areas (Indiranagar, Koramangala, Jayanagar, Whitefield).
1. Add your serviceable areas (**Area Name**, **City**, **Postal Code**, **Fee (₹)**, **Min Order (₹)**, **Travel Buffer (m)**).
2. Toggle **Active / Inactive** on any area.
3. Test an unsupported area by confirming only configured active areas appear in the booking wizard, and verify orders below `minBookingAmount` are rejected by the backend (`MIN_BOOKING_NOT_MET`).
