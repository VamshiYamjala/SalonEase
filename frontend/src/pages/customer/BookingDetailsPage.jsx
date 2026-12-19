import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, Printer, Star } from 'lucide-react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import ConfirmModal from '../../components/common/ConfirmModal';
import StatusBadge from '../../components/common/StatusBadge';
import BookingProgressTracker from '../../components/booking/BookingProgressTracker';
import {
  cancelBooking,
  fetchAvailability,
  fetchBookingById,
  rescheduleBooking,
} from '../../services/bookingService';
import { fetchBookingReceipts } from '../../services/paymentService';
import { submitReview } from '../../services/reviewService';

function formatLocalDate(dateObj) {
  const year = dateObj.getFullYear();
  const month = String(dateObj.getMonth() + 1).padStart(2, '0');
  const day = String(dateObj.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export default function BookingDetailsPage() {
  const { id } = useParams();
  const [booking, setBooking] = useState(null);
  const [receipts, setReceipts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  // Cancel modal
  const [showCancelModal, setShowCancelModal] = useState(false);
  const [cancelReason, setCancelReason] = useState('');
  const [cancelling, setCancelling] = useState(false);

  // Reschedule
  const [rescheduleDate, setRescheduleDate] = useState('');
  const [rescheduleSlots, setRescheduleSlots] = useState([]);
  const [selectedNewSlot, setSelectedNewSlot] = useState('');

  // Review
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');

  const loadDetails = async () => {
    setLoading(true);
    try {
      const [bRes, rRes] = await Promise.all([
        fetchBookingById(id),
        fetchBookingReceipts(id).catch(() => ({ data: [] })),
      ]);
      setBooking(bRes?.data || null);
      setReceipts(rRes?.data || []);
    } catch (err) {
      setError(err?.message || 'Could not load booking.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDetails();
  }, [id]);

  const handleLoadRescheduleSlots = async (nextDate) => {
    setRescheduleDate(nextDate);
    setSelectedNewSlot('');
    if (!nextDate || !booking) return;
    try {
      const params = {
        date: nextDate,
        serviceIds: booking.services.map((s) => s.serviceId),
        stylistId: booking.stylistId,
        bookingType: booking.bookingType,
      };
      if (booking.bookingType === 'HOME_SERVICE' && booking.homeServiceAddress?.serviceAreaId) {
        params.serviceAreaId = booking.homeServiceAddress.serviceAreaId;
      }
      const res = await fetchAvailability(params);
      setRescheduleSlots(res?.data?.slots || []);
    } catch (err) {
      setError(err?.message || 'Could not check slots for reschedule.');
    }
  };

  const handleReschedule = async () => {
    if (!selectedNewSlot) return;
    setError('');
    setMessage('');
    try {
      await rescheduleBooking(booking.id, {
        newAppointmentStart: selectedNewSlot,
        reason: 'Customer requested reschedule',
      });
      setMessage('Appointment rescheduled.');
      setRescheduleDate('');
      setRescheduleSlots([]);
      await loadDetails();
    } catch (err) {
      setError(err?.message || 'Reschedule failed.');
    }
  };

  const handleCancelConfirm = async () => {
    if (!cancelReason.trim()) return;
    setCancelling(true);
    setError('');
    try {
      const res = await cancelBooking(booking.id, { reason: cancelReason.trim() });
      const info = res?.data;
      setShowCancelModal(false);
      setMessage(
        info?.policyRefundEligible
          ? `Booking cancelled. Refund of ₹${info.calculatedRefundAmount} is pending admin approval.`
          : 'Booking cancelled according to salon policy.'
      );
      await loadDetails();
    } catch (err) {
      setError(err?.message || 'Cancellation failed.');
    } finally {
      setCancelling(false);
    }
  };

  const handleReviewSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await submitReview({ bookingId: booking.id, rating: Number(rating), comment });
      setMessage('Thank you! Your review has been published.');
    } catch (err) {
      setError(err?.message || 'Could not submit review.');
    }
  };

  if (loading) {
    return <div className="mx-auto max-w-4xl px-4 py-12 text-sm text-taupe">Loading booking...</div>;
  }

  if (!booking) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <Card><p className="text-sm text-roseDark">{error || 'Booking not found.'}</p></Card>
      </div>
    );
  }

  const canCancel = ['PAYMENT_REQUIRED', 'PAYMENT_SUBMITTED', 'CONFIRMED'].includes(booking.status);
  const canReschedule = ['CONFIRMED', 'PAYMENT_REQUIRED'].includes(booking.status);

  return (
    <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
      <Link to="/appointments" className="inline-flex items-center gap-2 text-sm text-taupe hover:text-charcoal">
        <ArrowLeft className="h-4 w-4" /> Back to My Appointments
      </Link>

      <div className="mt-4 flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="font-mono text-xs text-roseDark">{booking.bookingReference}</p>
          <h1 className="mt-1 text-3xl font-semibold text-charcoal">Booking Details</h1>
        </div>
        <div className="flex items-center gap-2">
          <StatusBadge status={booking.status} />
          <StatusBadge status={booking.paymentStatus} />
        </div>
      </div>

      {error && (
        <div role="alert" className="mt-4 rounded-xl border border-roseAccent/40 bg-roseAccent/10 p-3 text-sm text-roseDark">
          {error}
        </div>
      )}
      {message && (
        <div role="status" className="mt-4 rounded-xl border border-emerald-700/30 bg-emerald-50 p-3 text-sm text-emerald-900">
          {message}
        </div>
      )}

      <Card className="mt-6">
        <BookingProgressTracker status={booking.status} />
      </Card>

      <div className="mt-6 grid gap-6 md:grid-cols-2">
        <Card>
          <h2 className="text-xl font-semibold text-charcoal">Appointment Info</h2>
          <dl className="mt-4 space-y-2.5 text-sm">
            <div className="flex justify-between">
              <dt className="text-taupe">Stylist</dt>
              <dd className="font-medium text-charcoal">{booking.stylistName}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-taupe">Type</dt>
              <dd className="font-medium text-charcoal">{booking.bookingType.replace('_', ' ')}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-taupe">Date &amp; Time</dt>
              <dd className="font-medium text-charcoal">
                {new Date(booking.appointmentStart).toLocaleString()}
              </dd>
            </div>
          </dl>

          <h3 className="mt-5 text-xs font-semibold uppercase tracking-wider text-taupe">Services</h3>
          <ul className="mt-2 divide-y divide-sand text-sm">
            {booking.services.map((s) => (
              <li key={s.serviceId} className="flex justify-between py-2">
                <span>
                  {s.serviceName} ({s.durationMinutes}m)
                </span>
                <span className="font-medium">₹{s.totalPrice}</span>
              </li>
            ))}
          </ul>

          {booking.homeServiceAddress && (
            <div className="mt-4 rounded-xl border border-sand bg-cream/60 p-3 text-xs text-espresso">
              <p className="font-semibold">Home-Service Address</p>
              <p className="mt-1">
                {booking.homeServiceAddress.flatHouseNo}, {booking.homeServiceAddress.street},{' '}
                {booking.homeServiceAddress.area}, {booking.homeServiceAddress.city} -{' '}
                {booking.homeServiceAddress.postalCode}
              </p>
              <p className="mt-0.5 text-taupe">Phone: {booking.homeServiceAddress.contactPhone}</p>
            </div>
          )}
        </Card>

        <Card>
          <h2 className="text-xl font-semibold text-charcoal">Payment Summary</h2>
          <dl className="mt-4 space-y-2.5 text-sm">
            <div className="flex justify-between">
              <dt className="text-taupe">Services Subtotal</dt>
              <dd>₹{booking.subtotal}</dd>
            </div>
            {Number(booking.homeServiceFee) > 0 && (
              <div className="flex justify-between">
                <dt className="text-taupe">Home-Service Fee</dt>
                <dd>₹{booking.homeServiceFee}</dd>
              </div>
            )}
            <div className="flex justify-between border-t border-sand pt-2 font-semibold text-charcoal">
              <dt>Total Amount</dt>
              <dd>₹{booking.totalAmount}</dd>
            </div>
            <div className="flex justify-between text-emerald-800">
              <dt>Advance Paid</dt>
              <dd>₹{booking.advancePaid}</dd>
            </div>
            <div className="flex justify-between font-semibold text-charcoal">
              <dt>Remaining Balance Due</dt>
              <dd>₹{booking.balanceDue}</dd>
            </div>
          </dl>

          <div className="mt-6 flex flex-wrap gap-3">
            {booking.status === 'PAYMENT_REQUIRED' && (
              <Link to={`/bookings/${booking.id}/pay`}>
                <Button>Pay 20% Advance via UPI</Button>
              </Link>
            )}
            {canCancel && (
              <Button variant="secondary" onClick={() => setShowCancelModal(true)}>
                Cancel Booking
              </Button>
            )}
          </div>
        </Card>
      </div>

      {canReschedule && (
        <Card className="mt-6">
          <h2 className="flex items-center gap-2 text-xl font-semibold text-charcoal">
            <Calendar className="h-5 w-5 text-goldAccent" /> Reschedule Appointment
          </h2>
          <div className="mt-4 flex flex-wrap items-center gap-3">
            <input
              type="date"
              value={rescheduleDate}
              min={formatLocalDate(new Date())}
              onChange={(e) => handleLoadRescheduleSlots(e.target.value)}
              className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
            />
            {rescheduleSlots.length > 0 && (
              <select
                value={selectedNewSlot}
                onChange={(e) => setSelectedNewSlot(e.target.value)}
                className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
              >
                <option value="">Choose new time...</option>
                {rescheduleSlots.map((sl) => (
                  <option key={sl.appointmentStartUtc} value={sl.appointmentStartUtc}>
                    {sl.startTime} – {sl.endTime}
                  </option>
                ))}
              </select>
            )}
            <Button onClick={handleReschedule} disabled={!selectedNewSlot}>
              Confirm Reschedule
            </Button>
          </div>
        </Card>
      )}

      {receipts.length > 0 && (
        <Card className="mt-6">
          <div className="flex items-center justify-between">
            <h2 className="text-xl font-semibold text-charcoal">Payment Receipts</h2>
            <Button variant="secondary" className="gap-1.5 text-xs" onClick={() => window.print()}>
              <Printer className="h-4 w-4" /> Print Receipt
            </Button>
          </div>
          <div className="mt-4 space-y-3">
            {receipts.map((r) => (
              <div key={r.paymentId} className="rounded-xl border border-sand bg-cream/60 p-4 text-sm">
                <div className="flex flex-wrap justify-between gap-2">
                  <span className="font-mono font-semibold text-charcoal">{r.receiptNumber}</span>
                  <span className="font-semibold text-emerald-800">
                    ₹{r.paymentAmount} ({r.paymentType} · {r.method})
                  </span>
                </div>
                <p className="mt-1 text-xs text-taupe">
                  Received {new Date(r.receivedAt).toLocaleString()}
                  {r.transactionReference ? ` · Ref: ${r.transactionReference}` : ''}
                </p>
              </div>
            ))}
          </div>
        </Card>
      )}

      {booking.status === 'COMPLETED' && (
        <Card className="mt-6">
          <h2 className="flex items-center gap-2 text-xl font-semibold text-charcoal">
            <Star className="h-5 w-5 text-goldAccent" /> Share Your Experience
          </h2>
          <form onSubmit={handleReviewSubmit} className="mt-4 space-y-3">
            <div>
              <label className="block text-xs font-medium text-espresso">Rating (1–5)</label>
              <select
                value={rating}
                onChange={(e) => setRating(e.target.value)}
                className="mt-1 rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
              >
                {[5, 4, 3, 2, 1].map((n) => (
                  <option key={n} value={n}>{n} Stars</option>
                ))}
              </select>
            </div>
            <textarea
              rows={3}
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              placeholder="How was your stylist and treatment?"
              className="w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
            />
            <Button type="submit">Submit Review</Button>
          </form>
        </Card>
      )}

      <ConfirmModal
        open={showCancelModal}
        title="Cancel Appointment?"
        description="Cancellations are evaluated against the salon notice policy. Refunds on verified advances require administrator approval."
        confirmLabel="Confirm Cancellation"
        confirmVariant="accent"
        loading={cancelling}
        onConfirm={handleCancelConfirm}
        onCancel={() => setShowCancelModal(false)}
      >
        <textarea
          rows={3}
          value={cancelReason}
          onChange={(e) => setCancelReason(e.target.value)}
          placeholder="Please enter your reason for cancelling..."
          className="w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
        />
      </ConfirmModal>
    </div>
  );
}
