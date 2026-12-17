import { useEffect, useState } from 'react';
import AdminLayout from '../../components/layout/AdminLayout';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import {
  fetchGeneralSettings,
  fetchPaymentSettings,
  updateGeneralSettings,
  updatePaymentSettings,
} from '../../services/adminService';

export default function AdminSettingsPage() {
  const [paySettings, setPaySettings] = useState(null);
  const [genSettings, setGenSettings] = useState(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([fetchPaymentSettings(), fetchGeneralSettings()])
      .then(([p, g]) => {
        setPaySettings(p?.data || null);
        setGenSettings(g?.data || null);
      })
      .catch((err) => setError(err?.message || 'Unable to load settings.'));
  }, []);

  const savePaymentSettings = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await updatePaymentSettings({
        ...paySettings,
        advancePercentage: Number(paySettings.advancePercentage),
        minimumAdvanceAmount: Number(paySettings.minimumAdvanceAmount),
        reviewEscalationMinutes: Number(paySettings.reviewEscalationMinutes),
        maxPaymentRetries: Number(paySettings.maxPaymentRetries),
        holdDurationMinutes: Number(paySettings.holdDurationMinutes),
      });
      setMessage('UPI payment settings saved.');
    } catch (err) {
      setError(err?.message || 'Failed to update UPI settings.');
    }
  };

  const saveGeneralSettings = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await updateGeneralSettings({
        ...genSettings,
        slotIntervalMinutes: Number(genSettings.slotIntervalMinutes),
        minCancellationNoticeHours: Number(genSettings.minCancellationNoticeHours),
        defaultRefundPercentage: Number(genSettings.defaultRefundPercentage),
        cancellationFee: Number(genSettings.cancellationFee),
        allowRescheduleHoursBefore: Number(genSettings.allowRescheduleHoursBefore),
        maxReschedulesPerBooking: Number(genSettings.maxReschedulesPerBooking),
      });
      setMessage('General & cancellation policy settings saved.');
    } catch (err) {
      setError(err?.message || 'Failed to update general settings.');
    }
  };

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Salon &amp; UPI Settings</h1>
        {error && <div role="alert" className="mt-4 rounded-xl bg-roseAccent/10 p-3 text-sm text-roseDark">{error}</div>}
        {message && <div role="status" className="mt-4 rounded-xl bg-emerald-50 p-3 text-sm text-emerald-900">{message}</div>}

        <div className="mt-6 grid gap-6 lg:grid-cols-2">
          {paySettings && (
            <Card>
              <h2 className="text-xl font-semibold text-charcoal">Merchant UPI &amp; Advance Rules</h2>
              <form onSubmit={savePaymentSettings} className="mt-4 space-y-3 text-sm">
                <div>
                  <label className="block text-xs font-medium">Merchant UPI ID</label>
                  <input
                    type="text"
                    value={paySettings.merchantUpiId}
                    onChange={(e) => setPaySettings({ ...paySettings, merchantUpiId: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium">Merchant Display Name</label>
                  <input
                    type="text"
                    value={paySettings.merchantDisplayName}
                    onChange={(e) => setPaySettings({ ...paySettings, merchantDisplayName: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                  />
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium">Advance %</label>
                    <input
                      type="number"
                      step="0.01"
                      value={paySettings.advancePercentage}
                      onChange={(e) => setPaySettings({ ...paySettings, advancePercentage: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium">Min Advance (₹)</label>
                    <input
                      type="number"
                      step="0.01"
                      value={paySettings.minimumAdvanceAmount}
                      onChange={(e) => setPaySettings({ ...paySettings, minimumAdvanceAmount: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                </div>
                <div className="grid grid-cols-3 gap-2">
                  <div>
                    <label className="block text-xs font-medium">Hold (mins)</label>
                    <input
                      type="number"
                      value={paySettings.holdDurationMinutes}
                      onChange={(e) => setPaySettings({ ...paySettings, holdDurationMinutes: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium">Retries</label>
                    <input
                      type="number"
                      value={paySettings.maxPaymentRetries}
                      onChange={(e) => setPaySettings({ ...paySettings, maxPaymentRetries: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium">Escalation (m)</label>
                    <input
                      type="number"
                      value={paySettings.reviewEscalationMinutes}
                      onChange={(e) => setPaySettings({ ...paySettings, reviewEscalationMinutes: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                </div>
                <Button type="submit">Save UPI Settings</Button>
              </form>
            </Card>
          )}

          {genSettings && (
            <Card>
              <h2 className="text-xl font-semibold text-charcoal">Cancellation &amp; Refund Policy</h2>
              <form onSubmit={saveGeneralSettings} className="mt-4 space-y-3 text-sm">
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium">Salon Name</label>
                    <input
                      type="text"
                      value={genSettings.salonName}
                      onChange={(e) => setGenSettings({ ...genSettings, salonName: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium">Timezone</label>
                    <input
                      type="text"
                      value={genSettings.salonTimezone}
                      onChange={(e) => setGenSettings({ ...genSettings, salonTimezone: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                </div>
                <div className="grid grid-cols-3 gap-2">
                  <div>
                    <label className="block text-xs font-medium">Cancel Notice (h)</label>
                    <input
                      type="number"
                      value={genSettings.minCancellationNoticeHours}
                      onChange={(e) => setGenSettings({ ...genSettings, minCancellationNoticeHours: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium">Refund %</label>
                    <input
                      type="number"
                      step="0.01"
                      value={genSettings.defaultRefundPercentage}
                      onChange={(e) => setGenSettings({ ...genSettings, defaultRefundPercentage: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium">Cancel Fee (₹)</label>
                    <input
                      type="number"
                      step="0.01"
                      value={genSettings.cancellationFee}
                      onChange={(e) => setGenSettings({ ...genSettings, cancellationFee: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2"
                    />
                  </div>
                </div>
                <label className="flex items-center gap-2 text-xs">
                  <input
                    type="checkbox"
                    checked={genSettings.advanceRefundable}
                    onChange={(e) => setGenSettings({ ...genSettings, advanceRefundable: e.target.checked })}
                  />
                  Advance refundable when cancelled within notice period
                </label>
                <Button type="submit">Save Policy Settings</Button>
              </form>
            </Card>
          )}
        </div>
      </div>
    </AdminLayout>
  );
}
