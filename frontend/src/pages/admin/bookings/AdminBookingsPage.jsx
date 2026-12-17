import { useEffect, useState } from 'react';
import AdminLayout from '../../../components/layout/AdminLayout';
import Button from '../../../components/common/Button';
import Card from '../../../components/common/Card';
import StatusBadge from '../../../components/common/StatusBadge';
import {
  fetchAdminBookings,
  updateAdminBookingStatus,
} from '../../../services/adminService';

export default function AdminBookingsPage() {
  const [bookings, setBookings] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadBookings = async () => {
    try {
      const res = await fetchAdminBookings();
      setBookings(res?.data || []);
    } catch (err) {
      setError(err?.message || 'Unable to load bookings.');
    }
  };

  useEffect(() => {
    loadBookings();
  }, []);

  const handleStatusChange = async (id, status) => {
    setError('');
    setMessage('');
    try {
      await updateAdminBookingStatus(id, { status });
      setMessage(`Updated booking status to ${status}.`);
      await loadBookings();
    } catch (err) {
      setError(err?.message || 'Status update failed.');
    }
  };

  const filtered = statusFilter === 'ALL'
    ? bookings
    : bookings.filter((b) => b.status === statusFilter);

  return (
    <AdminLayout>
      <div>
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-semibold text-charcoal">Appointments &amp; Calendar</h1>
            <p className="mt-1 text-sm text-taupe">View all customer bookings and manage appointment progress.</p>
          </div>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="rounded-full border border-sand bg-ivory px-4 py-2 text-xs font-medium"
          >
            <option value="ALL">All Statuses</option>
            <option value="PAYMENT_REQUIRED">Payment Required</option>
            <option value="PAYMENT_SUBMITTED">Payment Submitted</option>
            <option value="CONFIRMED">Confirmed</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
            <option value="EXPIRED">Expired</option>
          </select>
        </div>

        {error && <div role="alert" className="mt-4 rounded-xl bg-roseAccent/10 p-3 text-sm text-roseDark">{error}</div>}
        {message && <div role="status" className="mt-4 rounded-xl bg-emerald-50 p-3 text-sm text-emerald-900">{message}</div>}

        <div className="mt-6 space-y-3">
          {filtered.map((b) => (
            <Card key={b.id} className="flex flex-wrap items-center justify-between gap-4">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-mono text-xs font-semibold">{b.bookingReference}</span>
                  <StatusBadge status={b.status} />
                  <StatusBadge status={b.paymentStatus} />
                </div>
                <p className="mt-1 font-semibold text-charcoal">
                  {b.customerName} · {(b.services || []).map((s) => s.serviceName).join(' + ')}
                </p>
                <p className="text-xs text-taupe">
                  {new Date(b.appointmentStart).toLocaleString()} · Stylist: {b.stylistName} · Total ₹{b.totalAmount} (Bal ₹{b.balanceDue})
                </p>
              </div>
              <div className="flex gap-2">
                {b.status === 'CONFIRMED' && (
                  <Button variant="secondary" className="px-3 py-1.5 text-xs" onClick={() => handleStatusChange(b.id, 'IN_PROGRESS')}>
                    Start
                  </Button>
                )}
                {['CONFIRMED', 'IN_PROGRESS'].includes(b.status) && (
                  <Button className="px-3 py-1.5 text-xs" onClick={() => handleStatusChange(b.id, 'COMPLETED')}>
                    Complete
                  </Button>
                )}
              </div>
            </Card>
          ))}
        </div>
      </div>
    </AdminLayout>
  );
}
