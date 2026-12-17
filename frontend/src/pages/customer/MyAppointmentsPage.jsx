import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, Clock, ArrowRight } from 'lucide-react';
import Card from '../../components/common/Card';
import StatusBadge from '../../components/common/StatusBadge';
import { fetchMyBookings } from '../../services/bookingService';

export default function MyAppointmentsPage() {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchMyBookings()
      .then((res) => setBookings(res?.data || []))
      .catch((err) => setError(err?.message || 'Unable to load appointments.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
            Guest Schedule
          </p>
          <h1 className="mt-1 text-3xl font-semibold text-charcoal">My Appointments</h1>
        </div>
        <Link
          to="/book"
          className="rounded-full bg-charcoal px-6 py-2.5 text-sm font-medium text-ivory hover:bg-espresso"
        >
          New Booking
        </Link>
      </div>

      {error && (
        <div role="alert" className="mt-6 rounded-xl border border-roseAccent/40 bg-roseAccent/10 p-3 text-sm text-roseDark">
          {error}
        </div>
      )}

      {loading ? (
        <p className="mt-8 text-sm text-taupe">Loading your appointments...</p>
      ) : bookings.length === 0 ? (
        <Card className="mt-8 text-center">
          <p className="text-sm text-taupe">You have no appointments yet.</p>
          <Link to="/book" className="mt-3 inline-block text-sm font-semibold text-charcoal underline">
            Book your first salon ritual →
          </Link>
        </Card>
      ) : (
        <div className="mt-8 space-y-4">
          {bookings.map((b) => (
            <Card key={b.id} className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-mono text-xs font-semibold text-espresso">
                    {b.bookingReference}
                  </span>
                  <StatusBadge status={b.status} />
                  <StatusBadge status={b.paymentStatus} />
                </div>
                <p className="mt-2 text-lg font-semibold text-charcoal">
                  {(b.services || []).map((s) => s.serviceName).join(' + ')}
                </p>
                <div className="mt-1 flex flex-wrap gap-4 text-xs text-taupe">
                  <span className="flex items-center gap-1">
                    <Calendar className="h-3.5 w-3.5" />
                    {new Date(b.appointmentStart).toLocaleString()}
                  </span>
                  <span className="flex items-center gap-1">
                    <Clock className="h-3.5 w-3.5" />
                    Stylist: {b.stylistName} · {b.bookingType.replace('_', ' ')}
                  </span>
                </div>
              </div>

              <div className="flex items-center gap-3">
                <div className="text-right text-xs">
                  <p className="text-taupe">Total: ₹{b.totalAmount}</p>
                  <p className="font-semibold text-charcoal">Due: ₹{b.balanceDue}</p>
                </div>
                {b.status === 'PAYMENT_REQUIRED' && (
                  <Link
                    to={`/bookings/${b.id}/pay`}
                    className="rounded-full bg-roseAccent px-4 py-2 text-xs font-medium text-ivory hover:bg-roseDark"
                  >
                    Pay Advance
                  </Link>
                )}
                <Link
                  to={`/bookings/${b.id}`}
                  className="inline-flex items-center gap-1 rounded-full border border-sand px-4 py-2 text-xs font-medium text-charcoal hover:border-goldAccent"
                >
                  Details <ArrowRight className="h-3.5 w-3.5" />
                </Link>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
