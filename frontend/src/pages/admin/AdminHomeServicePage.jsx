import { useEffect, useState } from 'react';
import AdminLayout from '../../components/layout/AdminLayout';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import {
  createAdminArea,
  fetchAdminAreas,
  updateAdminArea,
} from '../../services/adminService';

export default function AdminHomeServicePage() {
  const [areas, setAreas] = useState([]);
  const [form, setForm] = useState({
    areaName: '',
    city: 'Bengaluru',
    postalCode: '',
    baseCharge: '200',
    minBookingAmount: '750',
    travelBufferMinutes: '30',
    active: true,
  });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = async () => {
    const res = await fetchAdminAreas();
    setAreas(res?.data || []);
  };

  useEffect(() => {
    load().catch(() => {});
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await createAdminArea({
        ...form,
        baseCharge: Number(form.baseCharge),
        minBookingAmount: Number(form.minBookingAmount),
        travelBufferMinutes: Number(form.travelBufferMinutes),
      });
      setMessage('Service area added.');
      setForm({ ...form, areaName: '', postalCode: '' });
      await load();
    } catch (err) {
      setError(err?.message || 'Failed to add service area.');
    }
  };

  const toggleActive = async (area) => {
    setError('');
    setMessage('');
    try {
      await updateAdminArea(area.id, { ...area, active: !area.active });
      setMessage(`${area.areaName} ${!area.active ? 'activated' : 'deactivated'}.`);
      await load();
    } catch (err) {
      setError(err?.message || 'Failed to update service area status.');
    }
  };

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Home-Service Areas &amp; Charges</h1>
        {error && <div role="alert" className="mt-4 rounded-xl bg-roseAccent/10 p-3 text-sm text-roseDark">{error}</div>}
        {message && <div role="status" className="mt-4 rounded-xl bg-emerald-50 p-3 text-sm text-emerald-900">{message}</div>}

        <div className="mt-6 grid gap-6 lg:grid-cols-12">
          <Card className="lg:col-span-5">
            <h2 className="text-xl font-semibold text-charcoal">Add Service Area</h2>
            <form onSubmit={handleCreate} className="mt-4 space-y-3">
              <input
                type="text"
                placeholder="Area Name"
                value={form.areaName}
                onChange={(e) => setForm({ ...form, areaName: e.target.value })}
                required
                className="w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
              />
              <div className="grid grid-cols-2 gap-3">
                <input
                  type="text"
                  placeholder="City"
                  value={form.city}
                  onChange={(e) => setForm({ ...form, city: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="text"
                  placeholder="Postal Code"
                  value={form.postalCode}
                  onChange={(e) => setForm({ ...form, postalCode: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-3 gap-2">
                <input
                  type="number"
                  placeholder="Fee (₹)"
                  value={form.baseCharge}
                  onChange={(e) => setForm({ ...form, baseCharge: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="number"
                  placeholder="Min Order (₹)"
                  value={form.minBookingAmount}
                  onChange={(e) => setForm({ ...form, minBookingAmount: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="number"
                  placeholder="Travel (m)"
                  value={form.travelBufferMinutes}
                  onChange={(e) => setForm({ ...form, travelBufferMinutes: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>
              <Button type="submit">Add Area</Button>
            </form>
          </Card>

          <Card className="lg:col-span-7">
            <h2 className="text-xl font-semibold text-charcoal">Configured Areas ({areas.length})</h2>
            <div className="mt-4 divide-y divide-sand">
              {areas.map((a) => (
                <div key={a.id} className="flex items-center justify-between py-3 text-sm">
                  <div>
                    <p className="font-medium text-charcoal">
                      {a.areaName}, {a.city} ({a.postalCode})
                    </p>
                    <p className="text-xs text-taupe">
                      Fee ₹{a.baseCharge} · Min ₹{a.minBookingAmount} · Travel buffer {a.travelBufferMinutes}m
                    </p>
                  </div>
                  <Button variant="secondary" className="px-3 py-1 text-xs" onClick={() => toggleActive(a)}>
                    {a.active ? 'Active' : 'Inactive'}
                  </Button>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    </AdminLayout>
  );
}
