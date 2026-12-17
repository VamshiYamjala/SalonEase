import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import AdminLayout from '../../../components/layout/AdminLayout';
import Card from '../../../components/common/Card';
import {
  fetchBookingsReport,
  fetchRevenueReport,
  fetchServicesReport,
} from '../../../services/adminService';

export default function AdminDashboardPage() {
  const [revenue, setRevenue] = useState(null);
  const [bookings, setBookings] = useState(null);
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      fetchRevenueReport().catch(() => null),
      fetchBookingsReport().catch(() => null),
      fetchServicesReport().catch(() => null),
    ])
      .then(([revRes, bRes, sRes]) => {
        setRevenue(revRes?.data || null);
        setBookings(bRes?.data || null);
        setServices(sRes?.data || []);
      })
      .finally(() => setLoading(false));
  }, []);

  const kpis = [
    { label: 'Total Bookings', value: bookings?.totalBookings ?? 0 },
    { label: 'Pending UPI Reviews', value: bookings?.pendingPaymentVerifications ?? 0, highlight: true },
    { label: 'Confirmed', value: bookings?.confirmedAppointments ?? 0 },
    { label: 'Total Revenue', value: `₹${Number(revenue?.totalRevenue || 0).toLocaleString('en-IN')}` },
    { label: 'Advance Collected', value: `₹${Number(revenue?.advanceCollections || 0).toLocaleString('en-IN')}` },
    { label: 'Outstanding Balances', value: `₹${Number(revenue?.outstandingBalances || 0).toLocaleString('en-IN')}` },
  ];

  return (
    <AdminLayout>
      <div>
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          Live Salon Metrics
        </p>
        <h1 className="mt-1 text-3xl font-semibold text-charcoal">Operations Overview</h1>

        <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {kpis.map((kpi) => (
            <Card key={kpi.label} className={kpi.highlight ? 'border-amber-300 bg-amber-50/40' : ''}>
              <p className="text-xs font-medium uppercase tracking-wider text-taupe">{kpi.label}</p>
              <p className="mt-2 text-2xl font-semibold text-charcoal">
                {loading ? '...' : kpi.value}
              </p>
            </Card>
          ))}
        </div>

        {(bookings?.pendingPaymentVerifications ?? 0) > 0 && (
          <Card className="mt-6 flex flex-wrap items-center justify-between gap-4 border-amber-300 bg-amber-50/50">
            <div>
              <p className="font-semibold text-charcoal">
                {bookings.pendingPaymentVerifications} UPI advance payment(s) awaiting manual verification
              </p>
              <p className="text-xs text-taupe">
                Compare submitted UTR references against actual bank/UPI credits before confirming bookings.
              </p>
            </div>
            <Link
              to="/admin/payments"
              className="rounded-full bg-charcoal px-5 py-2 text-xs font-medium text-ivory"
            >
              Review Payments
            </Link>
          </Card>
        )}

        <div className="mt-6 grid gap-6 lg:grid-cols-2">
          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Popular Services</h2>
            {services.length === 0 ? (
              <p className="mt-4 text-sm text-taupe">No service booking metrics recorded yet.</p>
            ) : (
              <div className="mt-4 h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={services.slice(0, 6)}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#EFE8DC" />
                    <XAxis dataKey="serviceName" tick={{ fontSize: 11 }} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="bookingCount" fill="#1F1D1B" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>

          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Daily Verified Collections</h2>
            {!revenue?.dailySeries?.length ? (
              <p className="mt-4 text-sm text-taupe">No verified payments collected yet.</p>
            ) : (
              <div className="mt-4 h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={revenue.dailySeries}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#EFE8DC" />
                    <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                    <YAxis tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="revenue" fill="#C4A265" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>
        </div>
      </div>
    </AdminLayout>
  );
}
