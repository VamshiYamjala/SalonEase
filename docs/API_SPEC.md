# SalonEase — REST API Specification

Base URL: `/api`
Interactive Swagger UI (when backend runs): `http://localhost:8080/swagger-ui.html`
Standard Response Envelope (`ApiResponse<T>`):
```json
{
  "success": true,
  "message": "Operation completed",
  "data": {},
  "timestamp": "2026-12-17T07:16:00Z"
}
```

## Implemented Endpoints

1. **System Health (Public)**
   - `GET /api/public/health` — Backend & DB connectivity status
2. **Authentication**
   - `POST /api/auth/register` — Customer registration + email OTP dispatch
   - `POST /api/auth/verify-email` — Verify 6-digit email OTP
   - `POST /api/auth/resend-otp` — Rate-limited OTP resend
   - `POST /api/auth/login` — Issues JWT access token + HttpOnly refresh cookie
   - `POST /api/auth/refresh` — Rotates refresh token (with reuse detection)
   - `POST /api/auth/logout` — Revokes refresh token and clears cookie
   - `GET /api/auth/me` — Current authenticated user profile (`Authenticated`)
3. **Service Catalog**
   - `GET /api/service-categories` — Active categories (`Public`)
   - `GET /api/services` — Active services with `categoryId`, `homeServiceOnly`, `search` filters (`Public`)
   - `GET /api/services/{id}` — Service details (`Public`)
   - `GET/POST /api/admin/service-categories`, `PUT /api/admin/service-categories/{id}` (`ADMIN`)
   - `GET/POST /api/admin/services`, `PUT/DELETE /api/admin/services/{id}` (`ADMIN`)
4. **Staff & Schedules**
   - `GET /api/staff` — Active stylists with `serviceId` / `serviceIds` / `homeServiceOnly` filters (`Public`)
   - `GET /api/staff/{id}` — Stylist profile (`Public`)
   - `GET/POST /api/admin/staff`, `PUT /api/admin/staff/{id}` (`ADMIN`)
   - `GET/PUT /api/admin/staff/{id}/schedule` (`ADMIN`)
   - `GET/POST /api/admin/staff/{id}/leaves`, `DELETE /api/admin/staff/{id}/leaves/{leaveId}` (`ADMIN`)
5. **Availability & Home Service**
   - `GET /api/availability` — Live slot intervals & authoritative quote (`Public`)
   - `GET /api/home-service/areas`, `GET /api/home-service/charges` (`Public`)
   - `GET/POST /api/admin/home-service/areas`, `PUT /api/admin/home-service/areas/{id}` (`ADMIN`)
6. **Bookings**
   - `POST /api/bookings/hold` — Concurrency-locked 5-minute temporary hold (`Authenticated`)
   - `POST /api/bookings` — Validate hold before payment (`Customer Owner`)
   - `GET /api/bookings/my` — Customer booking history (`Authenticated`)
   - `GET /api/bookings/{id}` — Booking details (`Owner / Assigned Staff / ADMIN`)
   - `POST /api/bookings/{id}/cancel` — Policy-based cancellation & refund request (`Owner / ADMIN`)
   - `POST /api/bookings/{id}/reschedule` — Locked slot reschedule (`Owner / ADMIN`)
7. **Payments & Receipts**
   - `POST /api/payments/qr` — Generate unique PaymentAttempt + ZXing UPI QR (`Owner`)
   - `GET /api/payments/{id}` — Payment attempt details (`Owner / ADMIN`)
   - `POST /api/payments/{id}/submit` — Multipart UTR + optional magic-byte verified screenshot (`Owner`)
   - `GET /api/payments/booking/{bookingId}/attempts` — Attempts for booking (`Owner / ADMIN`)
   - `GET /api/payments/my` — Customer verified payment ledger (`Authenticated`)
   - `POST /api/payments/balance` — Record remaining balance payment (`Assigned STAFF / ADMIN`)
   - `GET /api/payments/receipt/{id}`, `GET /api/payments/booking/{bookingId}/receipts` (`Owner / Assigned STAFF / ADMIN`)
8. **Admin Payment Verification & Operations**
   - `GET /api/admin/payments/pending`, `GET /api/admin/payments/history`, `GET /api/admin/payments/{id}`, `GET /api/admin/payments/{id}/evidence` (`ADMIN`)
   - `POST /api/admin/payments/{id}/approve` — Idempotent approval (`CONFIRMED`) (`ADMIN`)
   - `POST /api/admin/payments/{id}/reject` — Rejection with reason & retry rules (`ADMIN`)
   - `GET/PUT /api/admin/payment-settings`, `GET/PUT /api/admin/settings` (`ADMIN`)
   - `GET /api/admin/bookings`, `GET /api/admin/bookings/{id}`, `PUT /api/admin/bookings/{id}/status` (`ADMIN`)
   - `GET /api/admin/cancellations`, `POST /api/admin/cancellations/{id}/refund` (`ADMIN`)
   - `GET /api/admin/customers`, `GET /api/admin/notifications` (`ADMIN`)
   - `GET /api/admin/reports/{revenue,bookings,services,staff}` (`ADMIN`)
9. **Staff Portal & Reviews**
   - `GET /api/staff-portal/appointments`, `GET /api/staff-portal/appointments/{id}`, `PUT /api/staff-portal/appointments/{id}/status` (`STAFF / ADMIN`)
   - `GET /api/reviews` (`Public`), `POST /api/reviews` (`Customer Owner after COMPLETED`)
