import { useEffect, useState } from 'react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import StatusBadge from '../../components/common/StatusBadge';
import { useAuth } from '../../context/AuthContext';
import { recordBalancePayment } from '../../services/paymentService';
import {
  fetchAssignedAppointments,
  updateAssignedAppointmentStatus,
} from '../../services/staffPortalService';

export default function StaffDashboardPage() {
  const { user } = useAuth();
  const [appointments, setAppointments] = useState([]);
  const [balanceForm, setBalanceForm] = useState({ bookingId: null, amount: '', method: 'CASH', ref: '' });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadAppointments = async () => {
    try {
      const res = await fetchAssignedAppointments();
      setAppointments(res?.data || []);
    } catch (err) {
      setError(err?.message || 'Unable to load assigned appointments.');
    }
  };

  useEffect(() => {
    loadAppointments();
  }, []);

  const handleStatusUpdate = async (id, status) => {
    setError('');
    setMessage('');
    try {
      await updateAssignedAppointmentStatus(id, { status });
      setMessage(`Appointment marked ${status.replace('_', ' ')}.`);
      await loadAppointments();
    } catch (err) {
      setError(err?.message || 'Could not update status.');
    }
  };

  const handleRecordBalance = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await recordBalancePayment({
        bookingId: balanceForm.bookingId,
        amount: Number(balanceForm.amount),
        method: balanceForm.method,
        transactionReference: balanceForm.ref || null,
      });
      setMessage('Remaining balance recorded & receipt generated.');
      setBalanceForm({ bookingId: null, amount: '', method: 'CASH', ref: '' });
      await loadAppointments();
    } catch (err) {
      setError(err?.message || 'Failed to record balance payment.');
    }
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
      <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
        Stylist Workspace
      </p>
      <h1 className="mt-1 text-3xl font-semibold text-charcoal">
        Assigned Schedule — {user?.fullName}
      </h1>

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

      <div className="mt-6 space-y-4">
        {appointments.length === 0 ? (
          <Card><p className="text-sm text-taupe">No appointments assigned to you yet.</p></Card>
        ) : (
          appointments.map((appt) => (
            <Card key={appt.id}>
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-xs font-semibold">{appt.bookingReference}</span>
                    <StatusBadge status={appt.status} />
                    <StatusBadge status={appt.paymentStatus} />
                  </div>
                  <p className="mt-2 text-lg font-semibold text-charcoal">
                    Guest: {appt.customerName}
                  </p>
                  <p className="text-sm text-espresso">
                    {(appt.services || []).map((s) => s.serviceName).join(' + ')}
                  </p>
                  <p className="mt-1 text-xs text-taupe">
                    {new Date(appt.appointmentStart).toLocaleString()} · {appt.bookingType.replace('_', ' ')}
                    {appt.homeServiceAddress
                      ? ` · ${appt.homeServiceAddress.flatHouseNo}, ${appt.homeServiceAddress.street}, ${appt.homeServiceAddress.area} (${appt.homeServiceAddress.contactPhone})`
                      : ''}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {appt.status === 'CONFIRMED' && (
                    <>
                      <Button className="px-4 py-1.5 text-xs" onClick={() => handleStatusUpdate(appt.id, 'IN_PROGRESS')}>
                        Start Service
                      </Button>
                      <Button variant="secondary" className="px-4 py-1.5 text-xs" onClick={() => handleStatusUpdate(appt.id, 'NO_SHOW')}>
                        Mark No-Show
                      </Button>
                    </>
                  )}
                  {appt.status === 'IN_PROGRESS' && (
                    <Button className="px-4 py-1.5 text-xs" onClick={() => handleStatusUpdate(appt.id, 'COMPLETED')}>
                      Mark Completed
                    </Button>
                  )}
                  {['CONFIRMED', 'IN_PROGRESS', 'COMPLETED'].includes(appt.status) &&
                    Number(appt.balanceDue) > 0 && (
                      <Button
                        variant="accent"
                        className="px-4 py-1.5 text-xs"
                        onClick={() =>
                          setBalanceForm({
                            bookingId: appt.id,
                            amount: String(appt.balanceDue),
                            method: 'CASH',
                            ref: '',
                          })
                        }
                      >
                        Collect Balance (₹{appt.balanceDue})
                      </Button>
                    )}
                </div>
              </div>

              {balanceForm.bookingId === appt.id && (
                <form onSubmit={handleRecordBalance} className="mt-4 flex flex-wrap items-end gap-3 border-t border-sand pt-4">
                  <div>
                    <label className="block text-xs text-espresso">Amount (₹)</label>
                    <input
                      type="number"
                      step="0.01"
                      value={balanceForm.amount}
                      onChange={(e) => setBalanceForm({ ...balanceForm, amount: e.target.value })}
                      required
                      className="mt-1 w-32 rounded-xl border border-sand bg-cream px-3 py-1.5 text-sm"
                    />
                  </div>
                  <div>
                    <label className="block text-xs text-espresso">Method</label>
                    <select
                      value={balanceForm.method}
                      onChange={(e) => setBalanceForm({ ...balanceForm, method: e.target.value })}
                      className="mt-1 rounded-xl border border-sand bg-cream px-3 py-1.5 text-sm"
                    >
                      <option value="CASH">Cash</option>
                      <option value="UPI">UPI</option>
                      <option value="CARD">Card</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs text-espresso">Reference (optional)</label>
                    <input
                      type="text"
                      value={balanceForm.ref}
                      onChange={(e) => setBalanceForm({ ...balanceForm, ref: e.target.value })}
                      className="mt-1 rounded-xl border border-sand bg-cream px-3 py-1.5 text-sm"
                    />
                  </div>
                  <Button type="submit" className="px-4 py-1.5 text-xs">Record Payment</Button>
                  <Button
                    variant="secondary"
                    className="px-4 py-1.5 text-xs"
                    onClick={() => setBalanceForm({ bookingId: null, amount: '', method: 'CASH', ref: '' })}
                  >
                    Cancel
                  </Button>
                </form>
              )}
            </Card>
          ))
        )}
      </div>
    </div>
  );
}
