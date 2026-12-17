import { useEffect, useState } from 'react';
import { AlertTriangle, CheckCircle2, Eye, XCircle } from 'lucide-react';
import AdminLayout from '../../../components/layout/AdminLayout';
import Button from '../../../components/common/Button';
import Card from '../../../components/common/Card';
import ConfirmModal from '../../../components/common/ConfirmModal';
import StatusBadge from '../../../components/common/StatusBadge';
import {
  approvePayment,
  fetchPaymentDetail,
  fetchPaymentEvidenceBlob,
  fetchPaymentHistory,
  fetchPendingPayments,
  rejectPayment,
} from '../../../services/adminService';

const REJECTION_REASONS = [
  'Transaction not found',
  'Incorrect transaction reference',
  'Incorrect credited amount',
  'Duplicate transaction reference',
  'Payment not received',
  'Other',
];

export default function AdminPaymentsPage() {
  const [tab, setTab] = useState('pending');
  const [pending, setPending] = useState([]);
  const [history, setHistory] = useState([]);
  const [selected, setSelected] = useState(null);
  const [evidenceUrl, setEvidenceUrl] = useState(null);

  const [modalMode, setModalMode] = useState(null); // 'approve' | 'reject' | null
  const [creditedAmount, setCreditedAmount] = useState('');
  const [notes, setNotes] = useState('');
  const [rejectionReason, setRejectionReason] = useState(REJECTION_REASONS[0]);
  const [processing, setProcessing] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadLists = async () => {
    try {
      const [pRes, hRes] = await Promise.all([
        fetchPendingPayments(),
        fetchPaymentHistory(),
      ]);
      setPending(pRes?.data || []);
      setHistory(hRes?.data || []);
    } catch (err) {
      setError(err?.message || 'Failed to load payment verification queue.');
    }
  };

  useEffect(() => {
    loadLists();
    return () => {
      if (evidenceUrl) URL.revokeObjectURL(evidenceUrl);
    };
  }, []);

  const openDetail = async (id) => {
    setError('');
    if (evidenceUrl) {
      URL.revokeObjectURL(evidenceUrl);
      setEvidenceUrl(null);
    }
    try {
      const res = await fetchPaymentDetail(id);
      const detail = res?.data;
      setSelected(detail);
      setCreditedAmount(String(detail.expectedAmount));
      if (detail.hasEvidence) {
        const blob = await fetchPaymentEvidenceBlob(id);
        setEvidenceUrl(URL.createObjectURL(blob));
      }
    } catch (err) {
      setError(err?.message || 'Unable to load payment details.');
    }
  };

  const handleConfirmAction = async () => {
    if (!selected) return;
    setProcessing(true);
    setError('');
    setMessage('');
    try {
      if (modalMode === 'approve') {
        await approvePayment(selected.paymentAttemptId, {
          actualCreditedAmount: Number(creditedAmount),
          verificationNotes: notes,
        });
        setMessage(`Payment approved and booking ${selected.bookingReference} confirmed.`);
      } else if (modalMode === 'reject') {
        await rejectPayment(selected.paymentAttemptId, {
          rejectionReason,
          verificationNotes: notes,
        });
        setMessage(`Payment rejected for ${selected.bookingReference}.`);
      }
      setModalMode(null);
      setNotes('');
      await loadLists();
      await openDetail(selected.paymentAttemptId);
    } catch (err) {
      setError(err?.message || 'Verification action failed.');
    } finally {
      setProcessing(false);
    }
  };

  const list = tab === 'pending' ? pending : history;

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Manual UPI Payment Verification</h1>
        <p className="mt-1 text-sm text-taupe">
          Compare each submitted UTR and expected 20% advance against actual bank/UPI credits before approving.
        </p>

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

        <div className="mt-6 flex gap-2">
          <Button
            variant={tab === 'pending' ? 'primary' : 'secondary'}
            onClick={() => setTab('pending')}
          >
            Pending Review ({pending.length})
          </Button>
          <Button
            variant={tab === 'history' ? 'primary' : 'secondary'}
            onClick={() => setTab('history')}
          >
            Verification History ({history.length})
          </Button>
        </div>

        <div className="mt-6 grid gap-6 lg:grid-cols-12">
          <div className="space-y-3 lg:col-span-6">
            {list.length === 0 ? (
              <Card>
                <p className="text-sm text-taupe">
                  {tab === 'pending' ? 'No pending UPI payments to verify.' : 'No verification history yet.'}
                </p>
              </Card>
            ) : (
              list.map((item) => (
                <Card
                  key={item.paymentAttemptId}
                  className={`cursor-pointer hover:border-goldAccent ${
                    selected?.paymentAttemptId === item.paymentAttemptId ? 'border-charcoal' : ''
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-mono text-xs font-semibold">{item.bookingReference}</span>
                        <StatusBadge status={item.attemptStatus} />
                        {item.overdueReview && (
                          <span className="inline-flex items-center gap-1 rounded-full bg-rose-100 px-2 py-0.5 text-[10px] font-semibold text-rose-800">
                            <AlertTriangle className="h-3 w-3" /> Overdue Review
                          </span>
                        )}
                      </div>
                      <p className="mt-1.5 font-medium text-charcoal">
                        {item.customerName} · ₹{item.expectedAmount}
                      </p>
                      <p className="text-xs text-taupe">
                        UTR: <span className="font-mono font-semibold text-espresso">{item.transactionReference || '—'}</span>
                      </p>
                    </div>
                    <Button
                      variant="secondary"
                      className="gap-1 px-3 py-1.5 text-xs"
                      onClick={() => openDetail(item.paymentAttemptId)}
                    >
                      <Eye className="h-3.5 w-3.5" /> Inspect
                    </Button>
                  </div>
                </Card>
              ))
            )}
          </div>

          <div className="lg:col-span-6">
            {!selected ? (
              <Card>
                <p className="text-sm text-taupe">
                  Select a payment submission on the left to inspect booking details, UTR, and uploaded screenshot evidence.
                </p>
              </Card>
            ) : (
              <Card>
                <div className="flex items-center justify-between">
                  <h2 className="text-2xl font-semibold text-charcoal">
                    {selected.bookingReference}
                  </h2>
                  <StatusBadge status={selected.attemptStatus} />
                </div>

                <dl className="mt-4 space-y-2 text-sm">
                  <div className="flex justify-between">
                    <dt className="text-taupe">Customer</dt>
                    <dd className="font-medium">{selected.customerName} ({selected.customerPhone})</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-taupe">Email</dt>
                    <dd>{selected.customerEmail}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-taupe">Services</dt>
                    <dd className="text-right">{selected.serviceNames.join(', ')}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-taupe">Stylist &amp; Slot</dt>
                    <dd>{selected.stylistName} · {new Date(selected.appointmentStart).toLocaleString()}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-taupe">Expected 20% Advance</dt>
                    <dd className="text-lg font-semibold text-charcoal">₹{selected.expectedAmount}</dd>
                  </div>
                  <div className="flex justify-between">
                    <dt className="text-taupe">Submitted UTR</dt>
                    <dd className="font-mono font-semibold text-espresso">{selected.transactionReference}</dd>
                  </div>
                </dl>

                {evidenceUrl && (
                  <div className="mt-4">
                    <p className="text-xs font-semibold uppercase tracking-wider text-taupe">
                      Uploaded Screenshot Evidence
                    </p>
                    <img
                      src={evidenceUrl}
                      alt="Customer UPI payment evidence"
                      className="mt-2 max-h-64 rounded-xl border border-sand object-contain"
                    />
                  </div>
                )}

                {selected.attemptStatus === 'UNDER_REVIEW' && (
                  <div className="mt-6 flex gap-3">
                    <Button
                      className="flex-1 gap-1.5"
                      onClick={() => setModalMode('approve')}
                    >
                      <CheckCircle2 className="h-4 w-4" /> Approve Payment
                    </Button>
                    <Button
                      variant="accent"
                      className="flex-1 gap-1.5"
                      onClick={() => setModalMode('reject')}
                    >
                      <XCircle className="h-4 w-4" /> Reject Payment
                    </Button>
                  </div>
                )}

                {selected.verification && (
                  <div className="mt-5 rounded-xl border border-sand bg-cream/60 p-3 text-xs">
                    <p className="font-semibold">
                      Decision: {selected.verification.decision} by {selected.verification.verifiedByName}
                    </p>
                    {selected.verification.rejectionReason && (
                      <p className="mt-1 text-roseDark">Reason: {selected.verification.rejectionReason}</p>
                    )}
                    {selected.verification.verificationNotes && (
                      <p className="mt-1 text-taupe">Notes: {selected.verification.verificationNotes}</p>
                    )}
                  </div>
                )}
              </Card>
            )}
          </div>
        </div>
      </div>

      <ConfirmModal
        open={modalMode === 'approve'}
        title="Approve UPI Payment"
        description="Confirm that you verified the credited amount in the salon's actual bank/UPI statement."
        confirmLabel="Confirm Approval"
        loading={processing}
        onConfirm={handleConfirmAction}
        onCancel={() => setModalMode(null)}
      >
        <div className="space-y-3">
          <div>
            <label className="block text-xs font-medium text-espresso">Actual Credited Amount (₹)</label>
            <input
              type="number"
              step="0.01"
              value={creditedAmount}
              onChange={(e) => setCreditedAmount(e.target.value)}
              className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-espresso">Verification Notes</label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Matched bank statement credit..."
              className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
            />
          </div>
        </div>
      </ConfirmModal>

      <ConfirmModal
        open={modalMode === 'reject'}
        title="Reject UPI Payment"
        description="Record a clear rejection reason. If retries remain under salon policy, the customer will be notified to retry."
        confirmLabel="Confirm Rejection"
        confirmVariant="accent"
        loading={processing}
        onConfirm={handleConfirmAction}
        onCancel={() => setModalMode(null)}
      >
        <div className="space-y-3">
          <div>
            <label className="block text-xs font-medium text-espresso">Rejection Reason</label>
            <select
              value={rejectionReason}
              onChange={(e) => setRejectionReason(e.target.value)}
              className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
            >
              {REJECTION_REASONS.map((r) => (
                <option key={r} value={r}>{r}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-espresso">Admin Notes</label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
            />
          </div>
        </div>
      </ConfirmModal>
    </AdminLayout>
  );
}
