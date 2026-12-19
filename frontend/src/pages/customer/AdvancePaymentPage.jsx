import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, Clock, Copy, QrCode, ShieldAlert, Upload } from 'lucide-react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import StatusBadge from '../../components/common/StatusBadge';
import BookingProgressTracker from '../../components/booking/BookingProgressTracker';
import { fetchBookingById } from '../../services/bookingService';
import { generateAdvanceQr, submitUtrPayment } from '../../services/paymentService';

function formatCountdown(msRemaining) {
  if (msRemaining <= 0) return '00:00';
  const totalSec = Math.floor(msRemaining / 1000);
  const mins = Math.floor(totalSec / 60);
  const secs = totalSec % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export default function AdvancePaymentPage() {
  const { bookingId } = useParams();
  const [booking, setBooking] = useState(null);
  const [attempt, setAttempt] = useState(null);
  const [utr, setUtr] = useState('');
  const [evidenceFile, setEvidenceFile] = useState(null);
  const [remainingMs, setRemainingMs] = useState(0);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const loadBookingAndQr = async (isCancelled = () => false) => {
    setLoading(true);
    setError('');
    try {
      const bRes = await fetchBookingById(bookingId);
      if (isCancelled()) return;
      const bData = bRes?.data;
      setBooking(bData);

      if (bData.status === 'PAYMENT_REQUIRED') {
        const qrRes = await generateAdvanceQr(bData.id);
        if (isCancelled()) return;
        const nextAttempt = qrRes?.data || null;
        if (!nextAttempt?.qrCodeDataUrl) {
          setError('UPI QR image could not be generated. Please check salon UPI settings or try again.');
        }
        setAttempt(nextAttempt);
      }
    } catch (err) {
      if (!isCancelled()) {
        setError(err?.message || 'Unable to load payment details.');
      }
    } finally {
      if (!isCancelled()) {
        setLoading(false);
      }
    }
  };

  useEffect(() => {
    let cancelled = false;
    loadBookingAndQr(() => cancelled);
    return () => {
      cancelled = true;
    };
  }, [bookingId]);

  useEffect(() => {
    const expiryIso = attempt?.expiresAt || booking?.holdExpiresAt;
    if (!expiryIso || booking?.status !== 'PAYMENT_REQUIRED') {
      return;
    }
    const tick = () => {
      const diff = new Date(expiryIso).getTime() - Date.now();
      setRemainingMs(Math.max(0, diff));
    };
    tick();
    const timer = setInterval(tick, 1000);
    return () => clearInterval(timer);
  }, [attempt?.expiresAt, booking?.holdExpiresAt, booking?.status]);

  const handleCopyUpi = () => {
    if (!attempt?.merchantUpiId) return;
    navigator.clipboard?.writeText(attempt.merchantUpiId);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  const handleSubmitUtr = async (e) => {
    e.preventDefault();
    if (!attempt?.id) return;
    setSubmitting(true);
    setError('');
    setSuccessMsg('');
    try {
      const res = await submitUtrPayment(attempt.id, {
        transactionReference: utr,
        customerPaidAt: new Date().toISOString(),
        evidenceFile,
      });
      setAttempt(res?.data || attempt);
      const refreshed = await fetchBookingById(bookingId);
      setBooking(refreshed?.data);
      setSuccessMsg('UPI transaction reference submitted. Your slot is preserved during admin verification.');
    } catch (err) {
      setError(err?.message || 'Could not submit transaction reference.');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-14 text-sm text-taupe">
        Preparing your unique UPI QR payment...
      </div>
    );
  }

  if (!booking) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-14">
        <Card>
          <p className="text-sm text-roseDark">{error || 'Booking not found.'}</p>
        </Card>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
            Booking {booking.bookingReference}
          </p>
          <h1 className="mt-1 text-3xl font-semibold text-charcoal">20% Advance UPI Payment</h1>
        </div>
        <StatusBadge status={booking.status} />
      </div>

      <Card className="mt-6">
        <BookingProgressTracker status={booking.status} />
      </Card>

      {error && (
        <div role="alert" className="mt-6 rounded-xl border border-roseAccent/40 bg-roseAccent/10 px-4 py-3 text-sm text-roseDark">
          {error}
        </div>
      )}
      {successMsg && (
        <div role="status" className="mt-6 rounded-xl border border-emerald-700/30 bg-emerald-50 px-4 py-3 text-sm text-emerald-900">
          {successMsg}
        </div>
      )}

      {booking.status === 'PAYMENT_SUBMITTED' && (
        <Card className="mt-6 border-blue-200 bg-blue-50/40 p-8 text-center">
          <Clock className="mx-auto h-10 w-10 text-blue-700" />
          <h2 className="mt-3 text-2xl font-semibold text-charcoal">
            Payment Under Manual Verification
          </h2>
          <p className="mx-auto mt-2 max-w-lg text-sm text-taupe">
            Your slot is safely preserved while our administrator verifies the UPI transaction in the salon&apos;s bank statement. You will receive an email confirmation as soon as it is approved.
          </p>
          <div className="mt-6 flex justify-center gap-3">
            <Link to={`/bookings/${booking.id}`}>
              <Button variant="primary">View Booking Details</Button>
            </Link>
            <Link to="/appointments">
              <Button variant="secondary">My Appointments</Button>
            </Link>
          </div>
        </Card>
      )}

      {booking.status === 'CONFIRMED' && (
        <Card className="mt-6 border-emerald-200 bg-emerald-50/40 p-8 text-center">
          <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-700" />
          <h2 className="mt-3 text-2xl font-semibold text-charcoal">Booking Confirmed!</h2>
          <p className="mt-2 text-sm text-taupe">
            Advance of ₹{booking.advancePaid} verified. Remaining balance due after service: ₹{booking.balanceDue}.
          </p>
          <Link to={`/bookings/${booking.id}`} className="mt-6 inline-block">
            <Button>View Booking &amp; Receipt</Button>
          </Link>
        </Card>
      )}

      {booking.status === 'EXPIRED' && (
        <Card className="mt-6 border-amber-200 bg-amber-50/50 p-8 text-center">
          <ShieldAlert className="mx-auto h-10 w-10 text-amber-700" />
          <h2 className="mt-3 text-2xl font-semibold text-charcoal">5-Minute Slot Hold Expired</h2>
          <p className="mt-2 text-sm text-taupe">
            The unpaid hold expired and the slot has been released. Please create a new booking hold.
          </p>
          <Link to="/book" className="mt-6 inline-block">
            <Button>Book a New Slot</Button>
          </Link>
        </Card>
      )}

      {booking.status === 'PAYMENT_REQUIRED' && attempt && (
        <div className="mt-6 grid gap-6 lg:grid-cols-12">
          <Card className="flex flex-col items-center text-center lg:col-span-5">
            <div className="flex w-full items-center justify-between rounded-xl bg-amber-50 px-4 py-2 text-xs font-semibold text-amber-900">
              <span className="flex items-center gap-1.5">
                <Clock className="h-4 w-4" /> Hold Expires In
              </span>
              <span className="font-mono text-base">{formatCountdown(remainingMs)}</span>
            </div>

            {attempt.qrCodeDataUrl ? (
              <img
                src={attempt.qrCodeDataUrl}
                alt="SalonEase UPI Payment QR Code"
                className="mt-5 h-60 w-60 rounded-2xl border border-sand bg-white p-3"
              />
            ) : (
              <div className="mt-5 flex h-60 w-60 items-center justify-center rounded-2xl border border-sand bg-cream">
                <QrCode className="h-12 w-12 text-taupe" />
              </div>
            )}

            <p className="mt-4 text-xs text-taupe">Scan using GPay, PhonePe, Paytm, or BHIM</p>
            <p className="mt-2 text-2xl font-semibold text-charcoal">
              ₹{Number(attempt.expectedAmount).toLocaleString('en-IN')}
            </p>
            <p className="text-xs text-taupe">Ref: {attempt.attemptReference}</p>

            <div className="mt-4 flex w-full items-center justify-between rounded-xl border border-sand bg-cream px-3 py-2 text-xs">
              <span className="truncate font-medium text-espresso">{attempt.merchantUpiId}</span>
              <button
                type="button"
                onClick={handleCopyUpi}
                className="inline-flex items-center gap-1 font-semibold text-charcoal"
              >
                <Copy className="h-3.5 w-3.5" />
                {copied ? 'Copied' : 'Copy'}
              </button>
            </div>
          </Card>

          <Card className="lg:col-span-7">
            <h2 className="text-2xl font-semibold text-charcoal">Submit UPI Transaction Reference</h2>
            <p className="mt-2 text-sm text-taupe">
              {attempt.paymentInstructions ||
                'After completing the UPI transfer, enter your UTR / transaction reference below. Your booking remains pending until an administrator verifies the actual credit.'}
            </p>

            <form onSubmit={handleSubmitUtr} className="mt-6 space-y-4">
              <div>
                <label htmlFor="utr" className="block text-sm font-medium text-espresso">
                  UPI Transaction Reference / UTR *
                </label>
                <input
                  id="utr"
                  type="text"
                  value={utr}
                  onChange={(e) => setUtr(e.target.value)}
                  required
                  placeholder="e.g. 432198765432"
                  className="mt-1.5 w-full rounded-xl border border-sand bg-cream px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="evidence" className="block text-sm font-medium text-espresso">
                  Payment Screenshot (Optional · PNG/JPG/WEBP, max 5MB)
                </label>
                <label className="mt-1.5 flex cursor-pointer items-center gap-2 rounded-xl border border-dashed border-sand bg-cream/60 px-4 py-3 text-xs text-taupe hover:border-goldAccent">
                  <Upload className="h-4 w-4" />
                  <span>{evidenceFile ? evidenceFile.name : 'Choose payment screenshot...'}</span>
                  <input
                    id="evidence"
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={(e) => setEvidenceFile(e.target.files?.[0] || null)}
                    className="hidden"
                  />
                </label>
              </div>

              <Button
                type="submit"
                disabled={submitting || remainingMs === 0}
                className="w-full py-3"
              >
                {submitting ? 'Submitting for Verification...' : 'Submit Payment Reference'}
              </Button>
            </form>
          </Card>
        </div>
      )}
    </div>
  );
}
