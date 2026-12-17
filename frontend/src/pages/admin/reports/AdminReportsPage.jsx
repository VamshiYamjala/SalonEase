import { useEffect, useState } from 'react';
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
  fetchRevenueReport,
  fetchServicesReport,
  fetchStaffReport,
} from '../../../services/adminService';

export default function AdminReportsPage() {
  const [revenue, setRevenue] = useState(null);
  const [services, setServices] = useState([]);
  const [staff, setStaff] = useState([]);

  useEffect(() => {
    Promise.all([
      fetchRevenueReport().catch(() => null),
      fetchServicesReport().catch(() => null),
      fetchStaffReport().catch(() => null),
    ]).then(([r, s, st]) => {
      setRevenue(r?.data || null);
      setServices(s?.data || []);
      setStaff(st?.data || []);
    });
  }, []);

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Revenue &amp; Performance Analytics</h1>

        <div className="mt-6 grid gap-4 sm:grid-cols-4">
          <Card>
            <p className="text-xs text-taupe">Total Verified Revenue</p>
            <p className="mt-1 text-2xl font-semibold">₹{Number(revenue?.totalRevenue || 0).toLocaleString('en-IN')}</p>
          </Card>
          <Card>
            <p className="text-xs text-taupe">Advance Collections</p>
            <p className="mt-1 text-2xl font-semibold">₹{Number(revenue?.advanceCollections || 0).toLocaleString('en-IN')}</p>
          </Card>
          <Card>
            <p className="text-xs text-taupe">Balance Collections</p>
            <p className="mt-1 text-2xl font-semibold">₹{Number(revenue?.balanceCollections || 0).toLocaleString('en-IN')}</p>
          </Card>
          <Card>
            <p className="text-xs text-taupe">Outstanding Balances</p>
            <p className="mt-1 text-2xl font-semibold">₹{Number(revenue?.outstandingBalances || 0).toLocaleString('en-IN')}</p>
          </Card>
        </div>

        <div className="mt-6 grid gap-6 lg:grid-cols-2">
          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Service Revenue</h2>
            <div className="mt-4 h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={services}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#EFE8DC" />
                  <XAxis dataKey="serviceName" tick={{ fontSize: 11 }} />
                  <YAxis tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Bar dataKey="estimatedRevenue" fill="#B87A7A" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </Card>

          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Staff Performance</h2>
            <div className="mt-4 divide-y divide-sand text-sm">
              {staff.length === 0 ? (
                <p className="text-taupe">No staff booking records yet.</p>
              ) : (
                staff.map((st) => (
                  <div key={st.stylistName} className="flex justify-between py-2.5">
                    <span className="font-medium text-charcoal">{st.stylistName}</span>
                    <span className="text-taupe">
                      {st.completedBookings}/{st.totalBookings} completed · ₹{st.advanceCollected} advance
                    </span>
                  </div>
                ))
              )}
            </div>
          </Card>
        </div>
      </div>
    </AdminLayout>
  );
}
