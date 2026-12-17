import { Check } from 'lucide-react';

const STEPS = [
  { key: 'HOLD', label: 'Slot Held' },
  { key: 'PAYMENT', label: '20% Advance' },
  { key: 'REVIEW', label: 'Admin Review' },
  { key: 'CONFIRMED', label: 'Confirmed' },
  { key: 'COMPLETED', label: 'Completed' },
];

function resolveStepIndex(status) {
  switch (status) {
    case 'PAYMENT_REQUIRED':
      return 1;
    case 'PAYMENT_SUBMITTED':
      return 2;
    case 'CONFIRMED':
    case 'IN_PROGRESS':
      return 3;
    case 'COMPLETED':
      return 4;
    default:
      return 0;
  }
}

export default function BookingProgressTracker({ status }) {
  const activeIdx = resolveStepIndex(status);

  if (status === 'CANCELLED' || status === 'EXPIRED' || status === 'NO_SHOW') {
    return (
      <div className="rounded-xl border border-roseAccent/30 bg-roseAccent/10 px-4 py-3 text-xs font-medium text-roseDark">
        Booking Status: {status.replace(/_/g, ' ')}
      </div>
    );
  }

  return (
    <div className="grid grid-cols-5 gap-2">
      {STEPS.map((step, idx) => {
        const done = idx <= activeIdx;
        return (
          <div key={step.key} className="flex flex-col items-center text-center">
            <div
              className={`flex h-7 w-7 items-center justify-center rounded-full border text-xs font-semibold ${
                done
                  ? 'border-charcoal bg-charcoal text-ivory'
                  : 'border-sand bg-ivory text-taupe'
              }`}
            >
              {done ? <Check className="h-3.5 w-3.5" /> : idx + 1}
            </div>
            <span className={`mt-1.5 text-[11px] font-medium ${done ? 'text-charcoal' : 'text-taupe'}`}>
              {step.label}
            </span>
          </div>
        );
      })}
    </div>
  );
}
