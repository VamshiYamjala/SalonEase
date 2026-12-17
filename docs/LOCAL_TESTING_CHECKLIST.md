# SalonEase — Complete Local End-to-End Testing Checklist

Follow this practical checklist after starting MySQL, the Spring Boot backend (`:8080`), and the React frontend (`:5173`).

> **Prerequisite**: At least 1 stylist must be created under **Admin -> Staff & Schedules**, and **SMTP** must be configured in `backend/.env` for live OTP email delivery (otherwise inspect tests via automated suites or set `email_verified = 1` in SQL only for local dev testing).

---

## Automated Verification Baseline
Run both test suites first:
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
.\mvnw.cmd test

cd c:\Users\vamsh\Downloads\SalonEase\frontend
npm test
```

---

## Manual End-to-End Checklist (UI + Postman + MySQL)

| # | Feature to Test | How to Verify (UI / Postman / MySQL) | Expected Result |
|---|---|---|---|
| 1 | **Customer registration** | Open `http://localhost:5173/register`, fill Full Name, Email, Phone, Password, Confirm Password, submit. | Redirects to `/verify-email`; MySQL `users` has new row with `email_verified = 0` and `CUSTOMER` role. |
| 2 | **Email OTP & verification** | Check email inbox for 6-digit OTP; enter at `/verify-email`. | Success banner; `users.email_verified = 1`; logging in before verification returns `403 EMAIL_NOT_VERIFIED`. |
| 3 | **Login & logout** | Sign in at `/login`, refresh browser page, then click **Sign Out**. | Access token stays in memory (not `localStorage`), `/auth/refresh` cookie persists session across refresh, logout clears cookie (`Max-Age=0`) and revokes DB row in `refresh_tokens`. |
| 4 | **Admin login** | Sign in at `/admin/login` with your `SALONEASE_ADMIN_*` credentials. | Redirects to `/admin`; customer tokens receive `403` on `/api/admin/**`. |
| 5 | **Service management** | Go to `/admin/services`, create a category & service, edit price, deactivate one. | Changes immediately reflect in `GET /api/services` and `/services` page. |
| 6 | **Staff management** | Go to `/admin/staff`, add a stylist, assign services, edit Mon–Sat schedule, add a leave date. | Stylist appears on `/stylists`; leave date returns 0 slots on `/book` for that date. |
| 7 | **Availability** | Open `/book`, select 2 services + date. | Available slots adjust for total duration (`sum(durationMinutes)`) and exclude breaks/leaves. |
| 8 | **5-minute unpaid hold** | Select a slot and click **Reserve Slot & Pay 20% Advance** (`POST /api/bookings/hold`). | Redirects to `/bookings/{id}/pay` with live countdown from `holdExpiresAt`; after 5 mins unpaid, `BookingHoldExpiryScheduler` sets `status = EXPIRED` and frees the slot. |
| 9 | **Unique QR generation** | Inspect QR code on `/bookings/{id}/pay`. | Unique `attemptReference` and PNG QR (`upi://pay?...&am=<advance>&cu=INR&tr=<ref>`). |
| 10 | **Correct 20% advance** | Compare subtotal + home-service fee vs advance due. | `advanceRequired = min(total, max(minimumAdvance, total * 0.20))` rounded HALF_UP. |
| 11 | **Transaction-reference submission** | Enter UTR (e.g. `432198765432`) + optional PNG/JPG screenshot, submit. | `payment_attempts.status = UNDER_REVIEW`, `bookings.status = PAYMENT_SUBMITTED`; slot is **not** expired after 5 minutes. |
| 12 | **Duplicate transaction rejection** | On another booking hold, submit the same UTR (even with spaces/lowercase). | Backend rejects with `409 DUPLICATE_TRANSACTION_REFERENCE`. |
| 13 | **Manual admin approval** | Go to `/admin/payments`, click **Inspect**, enter credited amount, click **Approve Payment -> Confirm Approval**. | `bookings.status = CONFIRMED`, `payment_status = ADVANCE_PAID`, single `ADVANCE` row in `payments`; re-clicking approve does not create duplicates. |
| 14 | **Manual admin rejection** | Submit another booking UTR, click **Reject Payment** with reason `"Transaction not found"`. | `payment_attempts.status = REJECTED`, `bookings.status = PAYMENT_REQUIRED` (retry permitted up to `maxPaymentRetries`) with new `attemptReference` on retry. |
| 15 | **Booking confirmation** | Refresh customer `/appointments` & `/bookings/{id}`. | Progress tracker shows **Confirmed**; balance due = `total - advancePaid`. |
| 16 | **Email notifications** | Check recipient inboxes + `/admin/notifications` + `SELECT * FROM email_notifications`. | Rows show `SENT` (when SMTP configured) for OTP, payment submission, admin alert, confirmation/rejection, receipt. |
| 17 | **Home-service fee calculation** | On `/book`, choose **At-Home Service**, pick an area (e.g. Koramangala), enter address. | Area fee + travel buffer added; area min booking amount enforced; address snapshot saved in `home_service_addresses`. |
| 18 | **Double-booking prevention** | Open two browsers/Postman tabs for two customers and fire `POST /api/bookings/hold` simultaneously for the same stylist & time. | One receives `201 Created`; the second receives `409 SLOT_ALREADY_RESERVED`. |
| 19 | **Cancellation & refund** | On `/bookings/{id}` (>6h before appointment), click **Cancel Booking** -> go to `/admin/cancellations` -> enter refund UTR & **Confirm Refund Sent**. | Booking transitions `CANCELLED`, `paymentStatus: REFUND_PENDING -> REFUNDED`, `refunds.status = PROCESSED`. |
| 20 | **Remaining balance payment** | Log in at `/admin/login` as Stylist (`/staff`), click **Start Service -> Mark Completed -> Collect Balance**. | Remaining balance collected (`CASH`/`UPI`/`CARD`), `payment_status = FULLY_PAID`. |
| 21 | **Receipt generation** | Open `/payments` or `/bookings/{id}` as Customer -> **View Receipt** / **Print Receipt**. | Shows receipt number, itemized service snapshots, advance paid, and balance settled. |
| 22 | **Customer access restriction** | In Postman, call `GET /api/bookings/{otherCustomerBookingId}` or `POST /api/admin/payments/1/approve` with Customer A's JWT. | Returns `403 Forbidden`. |
| 23 | **Staff role restriction** | Call `GET /api/staff-portal/appointments/{otherStylistBookingId}` or `GET /api/admin/bookings` with Staff A's JWT. | Returns `403 Forbidden`; `/api/staff-portal/appointments` returns only Staff A's bookings. |
