export default function Card({ children, className = '' }) {
  return (
    <div
      className={`rounded-2xl bg-ivory border border-sand/80 p-6 shadow-soft transition-transform duration-200 ${className}`}
    >
      {children}
    </div>
  );
}
