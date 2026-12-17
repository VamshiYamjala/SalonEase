import { useEffect, useState } from 'react';
import AdminLayout from '../../../components/layout/AdminLayout';
import Button from '../../../components/common/Button';
import Card from '../../../components/common/Card';
import StatusBadge from '../../../components/common/StatusBadge';
import { fetchCancellations, processRefund } from '../../../services/adminService';

export default function AdminCancellationsPage() {
  const [items, setItems] = useState([]);
  const [refundRef, setRefundRef] = useState({});
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = async () => {
    try {
      const res = await fetchCancellations();
      setItems(res?.data || []);
    } catch (err) {
      setError(err?.message || 'Unable to load cancellations.');
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleRefundDecision = async (cancellationId, approve) => {
    setError('');
    setMessage('');
    try {
      await processRefund(cancellationId, {
        approve,
        externalRefundReference: refundRef[cancellationId] || '',
        method: 'UPI',
        notes: approve ? 'Refund confirmed by admin' : 'Refund declined per policy',
      });
      setMessage(approve ? 'Refund marked PROCESSED.' : 'Refund marked REJECTED.');
      await load();
    } catch (err) {
      setError(err?.message || 'Refund update failed.');
    }
  };

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Cancellations &amp; Manual Refunds</h1>
        <p className="mt-1 text-sm text-taupe">
          Record manual refund payouts only after confirming the refund transaction externally.
        </p>

        {error && <div role="alert" className="mt-4 rounded-xl bg-roseAccent/10 p-3 text-sm text-roseDark">{error}</div>}
        {message && <div role="status" className="mt-4 rounded-xl bg-emerald-50 p-3 text-sm text-emerald-900">{message}</div>}

        <div className="mt-6 space-y-4">
          {items.length === 0 ? (
            <Card><p className="text-sm text-taupe">No cancellation requests recorded.</p></Card>
          ) : (
            items.map((c) => (
              <Card key={c.id}>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-semibold">{c.bookingReference}</span>
                    <StatusBadge status={c.status} />
                    <StatusBadge status={c.refundStatus} />
                  </div>
                  <span className="text-sm font-semibold text-charcoal">
                    Eligible Refund: ₹{c.calculatedRefundAmount}
                  </span>
                </div>
                <p className="mt-2 text-sm text-espresso">
                  Customer: {c.customerName} · Reason: {c.reason}
                </p>
                {c.refundStatus === 'PENDING' && (
                  <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-sand pt-3">
                    <input
                      type="text"
                      placeholder="External Refund UTR / Ref..."
                      value={refundRef[c.id] || ''}
                      onChange={(e) => setRefundRef({ ...refundRef, [c.id]: e.target.value })}
                      className="rounded-xl border border-sand bg-cream px-3 py-1.5 text-sm"
                    />
                    <Button className="px-4 py-1.5 text-xs" onClick={() => handleRefundDecision(c.id, true)}>
                      Confirm Refund Sent
                    </Button>
                    <Button variant="accent" className="px-4 py-1.5 text-xs" onClick={() => handleRefundDecision(c.id, false)}>
                      Decline Refund
                    </Button>
                  </div>
                )}
              </Card>
            ))
          )}
        </div>
      </div>
    </AdminLayout>
  );
}
