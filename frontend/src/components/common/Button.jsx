export default function Button({
  children,
  variant = 'primary',
  className = '',
  type = 'button',
  ...props
}) {
  const base =
    'inline-flex items-center justify-center rounded-full px-6 py-2.5 text-sm font-medium transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-goldAccent/50 disabled:opacity-50 disabled:cursor-not-allowed';

  const variants = {
    primary: 'bg-charcoal text-ivory hover:bg-espresso shadow-soft',
    secondary: 'bg-ivory text-charcoal border border-sand hover:border-goldAccent',
    accent: 'bg-roseAccent text-ivory hover:bg-roseDark shadow-soft',
    ghost: 'text-charcoal hover:bg-sand/60',
  };

  return (
    <button
      type={type}
      className={`${base} ${variants[variant] || variants.primary} ${className}`}
      {...props}
    >
      {children}
    </button>
  );
}
