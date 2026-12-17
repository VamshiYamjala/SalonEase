import { NavLink } from 'react-router-dom';
import {
  BarChart3,
  Calendar,
  CreditCard,
  Home,
  LayoutDashboard,
  Mail,
  RotateCcw,
  Scissors,
  Settings,
  Users,
  UserCheck,
} from 'lucide-react';

const adminLinks = [
  { to: '/admin', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/admin/payments', label: 'UPI Verification', icon: CreditCard },
  { to: '/admin/bookings', label: 'Appointments', icon: Calendar },
  { to: '/admin/cancellations', label: 'Refunds & Cancels', icon: RotateCcw },
  { to: '/admin/services', label: 'Services', icon: Scissors },
  { to: '/admin/staff', label: 'Staff & Schedules', icon: UserCheck },
  { to: '/admin/customers', label: 'Customers', icon: Users },
  { to: '/admin/home-service', label: 'Home Service Areas', icon: Home },
  { to: '/admin/reports', label: 'Analytics', icon: BarChart3 },
  { to: '/admin/notifications', label: 'Email Logs', icon: Mail },
  { to: '/admin/settings', label: 'Settings & UPI', icon: Settings },
];

export default function AdminLayout({ children }) {
  return (
    <div className="mx-auto flex max-w-7xl flex-col gap-6 px-4 py-8 sm:px-6 lg:flex-row lg:px-8">
      <aside className="w-full shrink-0 lg:w-64">
        <div className="rounded-2xl border border-sand bg-ivory p-3 shadow-soft">
          <p className="px-3 py-2 text-[11px] font-semibold uppercase tracking-widest text-taupe">
            Operations Console
          </p>
          <nav className="mt-1 flex flex-row gap-1 overflow-x-auto lg:flex-col">
            {adminLinks.map(({ to, label, icon: Icon, end }) => (
              <NavLink
                key={to}
                to={to}
                end={end}
                className={({ isActive }) =>
                  `flex shrink-0 items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium transition ${
                    isActive
                      ? 'bg-charcoal text-ivory'
                      : 'text-espresso hover:bg-sand/60'
                  }`
                }
              >
                <Icon className="h-4 w-4" />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>
        </div>
      </aside>
      <div className="min-w-0 flex-1">{children}</div>
    </div>
  );
}
