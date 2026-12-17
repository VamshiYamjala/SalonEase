import { useEffect, useState } from 'react';
import { Receipt } from 'lucide-react';
import Card from '../../components/common/Card';
import StatusBadge from '../../components/common/StatusBadge';
import { fetchMyPayments, fetchReceiptByPaymentId } from '../../services/paymentService';

export default function PaymentHistoryPage() {
  const [payments, setPayments] = useState([]);
  const [selectedReceipt, setSelectedReceipt] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchMyPayments()
      .then((res) => setPayments(res?.data || []))
      .finally(() => setLoading(false));
  }, []);

  const viewReceipt = async (paymentId) => {
    const res = await fetchReceiptByPaymentId(paymentId);
    setSelectedReceipt(res?.data || null);
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
      <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
        Verified Ledger
      </p>
      <h1 className="mt-1 text-3xl font-semibold text-charcoal">Payment History &amp; Receipts</h1>

      {loading ? (
        <p className="mt-6 text-sm text-taupe">Loading payment records...</p>
      ) : payments.length === 0 ? (
        <Card className="mt-6 text-center">
          <p className="text-sm text-taupe">No verified payments recorded yet.</p>
        </Card>
      ) : (
        <div className="mt-6 grid gap-6 lg:grid-cols-12">
          <div className="space-y-3 lg:col-span-7">
            {payments.map((p) => (
              <Card key={p.id} className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-semibold text-charcoal">{p.receiptNumber}</span>
                    <StatusBadge status={p.status} />
                  </div>
                  <p className="mt-1 text-sm font-medium text-charcoal">
                    ₹{p.amount} · {p.paymentType} ({p.method})
                  </p>
                  <p className="text-xs text-taupe">
                    Booking {p.bookingReference} · {new Date(p.receivedAt).toLocaleString()}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => viewReceipt(p.id)}
                  className="inline-flex items-center gap-1.5 rounded-full border border-sand px-4 py-1.5 text-xs font-medium text-charcoal hover:border-goldAccent"
                >
                  <Receipt className="h-3.5 w-3.5" /> View Receipt
                </button>
              </Card>
            ))}
          </div>

          <div className="lg:col-span-5">
            {selectedReceipt && (
              <Card>
                <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
                  Official Receipt
                </p>
                <h2 className="mt-1 text-2xl font-semibold text-charcoal">
                  {selectedReceipt.salonName}
                </h2>
                <p className="text-xs text-taupe">{selectedReceipt.salonAddress}</p>
                <div className="mt-4 space-y-2 border-t border-sand pt-4 text-sm">
                  <div className="flex justify-between">
                    <span className="text-taupe">Receipt #</span>
                    <span className="font-mono font-semibold">{selectedReceipt.receiptNumber}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-taupe">Booking #</span>
                    <span className="font-mono">{selectedReceipt.bookingReference}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-taupe">Amount Paid</span>
                    <span className="font-semibold text-emerald-800">₹{selectedReceipt.paymentAmount}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-taupe">Balance Remaining</span>
                    <span>₹{selectedReceipt.balanceDue}</span>
                  </div>
                </div>
              </Card>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
