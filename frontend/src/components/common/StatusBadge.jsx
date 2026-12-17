const STYLE_MAP = {
  PAYMENT_REQUIRED: 'bg-amber-50 text-amber-800 border-amber-200',
  PAYMENT_SUBMITTED: 'bg-blue-50 text-blue-800 border-blue-200',
  UNDER_REVIEW: 'bg-blue-50 text-blue-800 border-blue-200',
  CONFIRMED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  ADVANCE_PAID: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  FULLY_PAID: 'bg-emerald-100 text-emerald-900 border-emerald-300',
  IN_PROGRESS: 'bg-indigo-50 text-indigo-800 border-indigo-200',
  COMPLETED: 'bg-stone-100 text-stone-800 border-stone-300',
  CANCELLED: 'bg-rose-50 text-rose-800 border-rose-200',
  REJECTED: 'bg-rose-50 text-rose-800 border-rose-200',
  EXPIRED: 'bg-stone-100 text-stone-600 border-stone-200',
  NO_SHOW: 'bg-rose-50 text-rose-800 border-rose-200',
  REFUND_PENDING: 'bg-amber-50 text-amber-800 border-amber-200',
  REFUNDED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  NOT_PAID: 'bg-stone-100 text-stone-700 border-stone-200',
  PARTIALLY_PAID: 'bg-amber-50 text-amber-800 border-amber-200',
  APPROVED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  CREATED: 'bg-amber-50 text-amber-800 border-amber-200',
  NON_REFUNDABLE: 'bg-stone-100 text-stone-700 border-stone-300',
};

export default function StatusBadge({ status }) {
  if (!status) return null;
  const classes = STYLE_MAP[status] || 'bg-sand text-espresso border-sand';
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${classes}`}
    >
      {status.replace(/_/g, ' ')}
    </span>
  );
}
