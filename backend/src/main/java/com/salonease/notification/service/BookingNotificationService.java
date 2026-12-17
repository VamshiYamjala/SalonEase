package com.salonease.notification.service;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.SalonSettings;
import com.salonease.booking.repository.SalonSettingsRepository;
import com.salonease.payment.entity.Payment;
import com.salonease.payment.entity.PaymentAttempt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class BookingNotificationService {

    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final EmailService emailService;
    private final SalonSettingsRepository salonSettingsRepository;

    public BookingNotificationService(EmailService emailService,
                                      SalonSettingsRepository salonSettingsRepository) {
        this.emailService = emailService;
        this.salonSettingsRepository = salonSettingsRepository;
    }

    public void notifyPaymentSubmitted(Booking booking, PaymentAttempt attempt) {
        String customerEmail = booking.getCustomer().getEmail();
        String customerName = EmailService.escapeHtml(booking.getCustomer().getFullName());
        String bookingRef = EmailService.escapeHtml(booking.getBookingReference());
        String utr = EmailService.escapeHtml(attempt.getTransactionReference());
        String amount = attempt.getExpectedAmount().toPlainString();

        String customerHtml = wrapCard(
                "Payment Submission Received",
                "<p>Hello " + customerName + ",</p>"
                        + "<p>We received your UPI transaction reference <strong>" + utr
                        + "</strong> for booking <strong>" + bookingRef + "</strong> (Advance: ₹" + amount + ").</p>"
                        + "<p>Your slot is preserved while our salon team verifies the payment in our bank/UPI statement.</p>"
        );

        String adminEmail = getContactEmail();
        String adminHtml = wrapCard(
                "New Pending UPI Payment Alert",
                "<p>Booking <strong>" + bookingRef + "</strong> (" + customerName + ") submitted UTR <strong>"
                        + utr + "</strong> for ₹" + amount + ".</p>"
                        + "<p>Please verify the actual account credit in the Admin Payment Verification dashboard.</p>"
        );

        afterCommit(() -> {
            emailService.sendNotificationSafe(
                    customerEmail,
                    "SalonEase — Payment Reference Received (" + booking.getBookingReference() + ")",
                    "PAYMENT_SUBMISSION_RECEIVED",
                    customerHtml,
                    booking.getId(),
                    attempt.getId(),
                    "PAY_SUBMIT_CUST_" + attempt.getId()
            );
            emailService.sendNotificationSafe(
                    adminEmail,
                    "SalonEase Alert — Pending UPI Verification (" + booking.getBookingReference() + ")",
                    "ADMIN_PENDING_PAYMENT_ALERT",
                    adminHtml,
                    booking.getId(),
                    attempt.getId(),
                    "PAY_SUBMIT_ADMIN_" + attempt.getId()
            );
        });
    }

    public void notifyBookingConfirmed(Booking booking, PaymentAttempt attempt) {
        String customerEmail = booking.getCustomer().getEmail();
        String customerName = EmailService.escapeHtml(booking.getCustomer().getFullName());
        String bookingRef = EmailService.escapeHtml(booking.getBookingReference());
        String stylist = EmailService.escapeHtml(booking.getStylist().getDisplayName());
        String formattedTime = formatSalonTime(booking);

        String html = wrapCard(
                "Booking Confirmed — Advance Approved",
                "<p>Hello " + customerName + ",</p>"
                        + "<p>Your advance payment of ₹" + booking.getAdvancePaid().toPlainString()
                        + " has been verified and your booking <strong>" + bookingRef + "</strong> is <strong>CONFIRMED</strong>.</p>"
                        + "<p><strong>Stylist:</strong> " + stylist + "<br/>"
                        + "<strong>Appointment:</strong> " + formattedTime + "<br/>"
                        + "<strong>Remaining Balance Due After Service:</strong> ₹" + booking.getBalanceDue().toPlainString() + "</p>"
        );

        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase — Booking Confirmed (" + booking.getBookingReference() + ")",
                "BOOKING_CONFIRMED",
                html,
                booking.getId(),
                attempt.getId(),
                "BOOKING_CONFIRMED_" + booking.getId()
        ));
    }

    public void notifyPaymentRejected(Booking booking, PaymentAttempt attempt, String reason, boolean canRetry) {
        String customerEmail = booking.getCustomer().getEmail();
        String customerName = EmailService.escapeHtml(booking.getCustomer().getFullName());
        String bookingRef = EmailService.escapeHtml(booking.getBookingReference());
        String safeReason = EmailService.escapeHtml(reason);

        String retryLine = canRetry
                ? "<p>You may submit a fresh payment attempt from your booking page before the retry window closes.</p>"
                : "<p>Maximum payment attempts were reached and this booking has been cancelled.</p>";

        String html = wrapCard(
                "Payment Verification Update",
                "<p>Hello " + customerName + ",</p>"
                        + "<p>Your UPI payment submission for booking <strong>" + bookingRef
                        + "</strong> could not be verified.</p>"
                        + "<p><strong>Reason:</strong> " + safeReason + "</p>"
                        + retryLine
        );

        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase — Payment Verification Rejected (" + booking.getBookingReference() + ")",
                "PAYMENT_REJECTED",
                html,
                booking.getId(),
                attempt.getId(),
                "PAYMENT_REJECTED_" + attempt.getId()
        ));
    }

    public void notifyOverduePaymentReview(PaymentAttempt attempt) {
        Booking booking = attempt.getBooking();
        String adminEmail = getContactEmail();
        String html = wrapCard(
                "Overdue UPI Payment Verification Alert",
                "<p>Payment attempt <strong>" + EmailService.escapeHtml(attempt.getAttemptReference())
                        + "</strong> for booking <strong>" + EmailService.escapeHtml(booking.getBookingReference())
                        + "</strong> has been awaiting manual review past the configured escalation threshold.</p>"
        );
        emailService.sendNotificationSafe(
                adminEmail,
                "SalonEase Escalation — Overdue Payment Review (" + booking.getBookingReference() + ")",
                "OVERDUE_PAYMENT_REVIEW_ALERT",
                html,
                booking.getId(),
                attempt.getId(),
                "OVERDUE_REVIEW_" + attempt.getId()
        );
    }

    public void notifyBalanceReceipt(Booking booking, Payment payment) {
        String customerEmail = booking.getCustomer().getEmail();
        String html = wrapCard(
                "Payment Receipt — Thank You for Visiting SalonEase",
                "<p>Hello " + EmailService.escapeHtml(booking.getCustomer().getFullName()) + ",</p>"
                        + "<p>Your balance payment of ₹" + payment.getAmount().toPlainString()
                        + " (" + payment.getMethod().name() + ") has been recorded.</p>"
                        + "<p><strong>Receipt Number:</strong> " + EmailService.escapeHtml(payment.getReceiptNumber())
                        + "<br/><strong>Booking Reference:</strong> " + EmailService.escapeHtml(booking.getBookingReference()) + "</p>"
        );
        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase Receipt " + payment.getReceiptNumber(),
                "BALANCE_PAYMENT_RECEIPT",
                html,
                booking.getId(),
                null,
                "RECEIPT_" + payment.getId()
        ));
    }

    public void notifyBookingCancelled(Booking booking, String reason, boolean refundPending) {
        String customerEmail = booking.getCustomer().getEmail();
        String refundNote = refundPending
                ? "<p>A refund request has been created per salon policy and is awaiting admin approval.</p>"
                : "<p>Based on salon cancellation policy, no refund is applicable.</p>";
        String html = wrapCard(
                "Booking Cancelled — " + EmailService.escapeHtml(booking.getBookingReference()),
                "<p>Hello " + EmailService.escapeHtml(booking.getCustomer().getFullName()) + ",</p>"
                        + "<p>Your booking <strong>" + EmailService.escapeHtml(booking.getBookingReference())
                        + "</strong> has been cancelled.</p>"
                        + "<p><strong>Reason:</strong> " + EmailService.escapeHtml(reason) + "</p>"
                        + refundNote
        );
        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase — Booking Cancelled (" + booking.getBookingReference() + ")",
                "BOOKING_CANCELLED",
                html,
                booking.getId(),
                null,
                "CANCELLED_" + booking.getId()
        ));
    }

    public void notifyRefundStatus(Booking booking, String statusLabel, String amountText, String notes) {
        String customerEmail = booking.getCustomer().getEmail();
        String html = wrapCard(
                "Refund Update — " + EmailService.escapeHtml(booking.getBookingReference()),
                "<p>Hello " + EmailService.escapeHtml(booking.getCustomer().getFullName()) + ",</p>"
                        + "<p>Your refund status for booking <strong>" + EmailService.escapeHtml(booking.getBookingReference())
                        + "</strong> is now <strong>" + EmailService.escapeHtml(statusLabel) + "</strong> (Amount: ₹"
                        + EmailService.escapeHtml(amountText) + ").</p>"
                        + (notes != null && !notes.isBlank()
                        ? "<p><strong>Notes:</strong> " + EmailService.escapeHtml(notes) + "</p>" : "")
        );
        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase — Refund Status Update (" + booking.getBookingReference() + ")",
                "REFUND_STATUS_UPDATE",
                html,
                booking.getId(),
                null,
                "REFUND_" + booking.getId() + "_" + statusLabel
        ));
    }

    public void notifyBookingRescheduled(Booking booking) {
        String customerEmail = booking.getCustomer().getEmail();
        String html = wrapCard(
                "Appointment Rescheduled",
                "<p>Hello " + EmailService.escapeHtml(booking.getCustomer().getFullName()) + ",</p>"
                        + "<p>Your booking <strong>" + EmailService.escapeHtml(booking.getBookingReference())
                        + "</strong> has been rescheduled.</p>"
                        + "<p><strong>Stylist:</strong> " + EmailService.escapeHtml(booking.getStylist().getDisplayName())
                        + "<br/><strong>New Time:</strong> " + formatSalonTime(booking) + "</p>"
        );
        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase — Appointment Rescheduled (" + booking.getBookingReference() + ")",
                "RESCHEDULE_CONFIRMATION",
                html,
                booking.getId(),
                null,
                "RESCHEDULE_" + booking.getId() + "_" + booking.getRescheduleCount()
        ));
    }

    public void notifyServiceCompleted(Booking booking) {
        String customerEmail = booking.getCustomer().getEmail();
        String html = wrapCard(
                "Thank You for Visiting SalonEase",
                "<p>Hello " + EmailService.escapeHtml(booking.getCustomer().getFullName()) + ",</p>"
                        + "<p>Your appointment <strong>" + EmailService.escapeHtml(booking.getBookingReference())
                        + "</strong> has been marked <strong>COMPLETED</strong>. We would love your review!</p>"
        );
        afterCommit(() -> emailService.sendNotificationSafe(
                customerEmail,
                "SalonEase — Service Completed (" + booking.getBookingReference() + ")",
                "SERVICE_COMPLETED",
                html,
                booking.getId(),
                null,
                "COMPLETED_" + booking.getId()
        ));
    }

    public void sendAppointmentReminder(Booking booking, String reminderType) {
        String html = wrapCard(
                "Appointment Reminder (" + reminderType + ")",
                "<p>Hello " + EmailService.escapeHtml(booking.getCustomer().getFullName()) + ",</p>"
                        + "<p>This is a friendly reminder for your upcoming appointment <strong>"
                        + EmailService.escapeHtml(booking.getBookingReference()) + "</strong> with "
                        + EmailService.escapeHtml(booking.getStylist().getDisplayName()) + " at <strong>"
                        + formatSalonTime(booking) + "</strong>.</p>"
        );
        emailService.sendNotificationSafe(
                booking.getCustomer().getEmail(),
                "SalonEase Reminder (" + reminderType + ") — " + booking.getBookingReference(),
                "APPOINTMENT_REMINDER_" + reminderType,
                html,
                booking.getId(),
                null,
                "REMINDER_" + reminderType + "_" + booking.getId()
        );
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private String getContactEmail() {
        return salonSettingsRepository.findTopByOrderByIdAsc()
                .map(SalonSettings::getContactEmail)
                .orElse("concierge@salonease.local");
    }

    private String formatSalonTime(Booking booking) {
        String tz = salonSettingsRepository.findTopByOrderByIdAsc()
                .map(SalonSettings::getSalonTimezone)
                .orElse("Asia/Kolkata");
        return DISPLAY_FMT.format(booking.getAppointmentStart().atZone(ZoneId.of(tz)));
    }

    private String wrapCard(String title, String bodyHtml) {
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px; background: #FAF7F2; color: #1F1D1B;">
                  <div style="background: #FFFDF9; border: 1px solid #EFE8DC; padding: 24px; border-radius: 12px;">
                    <h2 style="margin-top: 0; color: #1F1D1B;">%s</h2>
                    %s
                  </div>
                </div>
                """.formatted(EmailService.escapeHtml(title), bodyHtml);
    }
}
