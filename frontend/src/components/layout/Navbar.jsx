import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { Menu, X, Scissors, LogOut, User } from 'lucide-react';
import Button from '../common/Button';
import { useAuth } from '../../context/AuthContext';

const navLinks = [
  { to: '/', label: 'Home' },
  { to: '/services', label: 'Services' },
  { to: '/stylists', label: 'Stylists' },
  { to: '/reviews', label: 'Reviews' },
  { to: '/about', label: 'About' },
  { to: '/contact', label: 'Contact' },
];

export default function Navbar() {
  const [open, setOpen] = useState(false);
  const { isAuthenticated, user, hasRole, logout } = useAuth();
  const navigate = useNavigate();

  const dashboardPath = hasRole('ADMIN')
    ? '/admin'
    : hasRole('STAFF')
    ? '/staff'
    : '/dashboard';

  const handleLogout = async () => {
    await logout();
    setOpen(false);
    navigate('/');
  };

  return (
    <header className="sticky top-0 z-40 border-b border-sand bg-ivory/95 backdrop-blur">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-4 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-2.5 text-charcoal">
          <span className="flex h-9 w-9 items-center justify-center rounded-full bg-charcoal text-goldAccent">
            <Scissors className="h-4 w-4" />
          </span>
          <span className="font-serif text-2xl font-semibold tracking-tight">
            SalonEase
          </span>
        </Link>

        <nav className="hidden items-center gap-8 md:flex">
          {navLinks.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) =>
                `text-sm font-medium transition-colors ${
                  isActive
                    ? 'text-charcoal underline decoration-goldAccent decoration-2 underline-offset-8'
                    : 'text-taupe hover:text-charcoal'
                }`
              }
            >
              {link.label}
            </NavLink>
          ))}
        </nav>

        <div className="hidden items-center gap-3 md:flex">
          {isAuthenticated ? (
            <>
              <Link
                to={dashboardPath}
                className="inline-flex items-center gap-2 rounded-full border border-sand bg-ivory px-4 py-2 text-sm font-medium text-charcoal transition hover:border-goldAccent"
              >
                <User className="h-4 w-4" />
                <span>{user?.fullName?.split(' ')[0] || 'Account'}</span>
              </Link>
              <Button variant="ghost" onClick={handleLogout} className="gap-1.5 px-4">
                <LogOut className="h-4 w-4" />
                <span>Sign Out</span>
              </Button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="inline-flex items-center rounded-full px-4 py-2 text-sm font-medium text-charcoal transition hover:bg-sand/60"
              >
                Sign In
              </Link>
              <Link
                to="/book"
                className="inline-flex items-center rounded-full bg-charcoal px-6 py-2.5 text-sm font-medium text-ivory shadow-soft transition hover:bg-espresso"
              >
                Book Appointment
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="rounded-lg p-2 text-charcoal md:hidden"
          onClick={() => setOpen((prev) => !prev)}
          aria-label="Toggle navigation menu"
        >
          {open ? <X className="h-6 w-6" /> : <Menu className="h-6 w-6" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-sand bg-ivory px-4 py-4 md:hidden">
          <div className="flex flex-col gap-3">
            {navLinks.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                onClick={() => setOpen(false)}
                className="rounded-lg px-3 py-2 text-sm font-medium text-charcoal hover:bg-sand/50"
              >
                {link.label}
              </NavLink>
            ))}
            <div className="mt-2 flex flex-col gap-2 border-t border-sand pt-3">
              {isAuthenticated ? (
                <>
                  <Link to={dashboardPath} onClick={() => setOpen(false)}>
                    <Button variant="secondary" className="w-full">
                      My Dashboard
                    </Button>
                  </Link>
                  <Button variant="ghost" onClick={handleLogout} className="w-full">
                    Sign Out
                  </Button>
                </>
              ) : (
                <>
                  <Link to="/login" onClick={() => setOpen(false)}>
                    <Button variant="secondary" className="w-full">
                      Sign In
                    </Button>
                  </Link>
                  <Link to="/book" onClick={() => setOpen(false)}>
                    <Button variant="primary" className="w-full">
                      Book Appointment
                    </Button>
                  </Link>
                </>
              )}
            </div>
          </div>
        </div>
      )}
    </header>
  );
}
