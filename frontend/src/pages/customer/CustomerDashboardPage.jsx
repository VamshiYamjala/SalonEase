import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, CreditCard, Plus, User } from 'lucide-react';
import Card from '../../components/common/Card';
import StatusBadge from '../../components/common/StatusBadge';
import { useAuth } from '../../context/AuthContext';
import { fetchMyBookings } from '../../services/bookingService';

export default function CustomerDashboardPage() {
  const { user } = useAuth();
  const [bookings, setBookings] = useState([]);

  useEffect(() => {
    fetchMyBookings()
      .then((res) => setBookings(res?.data || []))
      .catch(() => {});
  }, []);

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
            Customer Account
          </p>
          <h1 className="mt-1 text-3xl font-semibold text-charcoal">
            Welcome, {user?.fullName}
          </h1>
        </div>
        <Link
          to="/book"
          className="inline-flex items-center gap-2 rounded-full bg-charcoal px-6 py-2.5 text-sm font-medium text-ivory hover:bg-espresso"
        >
          <Plus className="h-4 w-4" /> Book Appointment
        </Link>
      </div>

      <div className="mt-8 grid gap-4 sm:grid-cols-3">
        <Link to="/appointments">
          <Card className="hover:border-goldAccent">
            <Calendar className="h-5 w-5 text-goldAccent" />
            <h2 className="mt-3 text-xl font-semibold text-charcoal">My Appointments</h2>
            <p className="mt-1 text-xs text-taupe">{bookings.length} total bookings</p>
          </Card>
        </Link>
        <Link to="/payments">
          <Card className="hover:border-goldAccent">
            <CreditCard className="h-5 w-5 text-goldAccent" />
            <h2 className="mt-3 text-xl font-semibold text-charcoal">Payment History</h2>
            <p className="mt-1 text-xs text-taupe">View advance &amp; balance receipts</p>
          </Card>
        </Link>
        <Link to="/profile">
          <Card className="hover:border-goldAccent">
            <User className="h-5 w-5 text-goldAccent" />
            <h2 className="mt-3 text-xl font-semibold text-charcoal">Profile</h2>
            <p className="mt-1 text-xs text-taupe">{user?.email}</p>
          </Card>
        </Link>
      </div>

      <Card className="mt-8">
        <h2 className="text-2xl font-semibold text-charcoal">Recent Bookings</h2>
        {bookings.length === 0 ? (
          <p className="mt-3 text-sm text-taupe">No appointments booked yet.</p>
        ) : (
          <div className="mt-4 divide-y divide-sand">
            {bookings.slice(0, 5).map((b) => (
              <div key={b.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
                <div>
                  <p className="font-medium text-charcoal">
                    {b.bookingReference} — {(b.services || []).map((s) => s.serviceName).join(', ')}
                  </p>
                  <p className="text-xs text-taupe">
                    {new Date(b.appointmentStart).toLocaleString()} · Stylist: {b.stylistName}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={b.status} />
                  <Link
                    to={b.status === 'PAYMENT_REQUIRED' ? `/bookings/${b.id}/pay` : `/bookings/${b.id}`}
                    className="text-xs font-semibold text-charcoal underline"
                  >
                    {b.status === 'PAYMENT_REQUIRED' ? 'Complete Payment' : 'View'}
                  </Link>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
