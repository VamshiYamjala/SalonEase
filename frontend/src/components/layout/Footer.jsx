import { Link } from 'react-router-dom';
import { Scissors } from 'lucide-react';

export default function Footer() {
  return (
    <footer className="border-t border-sand bg-ivory">
      <div className="mx-auto grid max-w-7xl gap-8 px-4 py-12 sm:px-6 md:grid-cols-3 lg:px-8">
        <div>
          <div className="flex items-center gap-2 text-charcoal">
            <Scissors className="h-5 w-5 text-goldAccent" />
            <span className="font-serif text-xl font-semibold">SalonEase</span>
          </div>
          <p className="mt-3 text-sm leading-relaxed text-taupe">
            Refined salon &amp; at-home beauty appointments with transparent
            pricing, dedicated stylists, and verified UPI advance booking.
          </p>
        </div>

        <div>
          <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-taupe">
            Explore
          </h3>
          <ul className="mt-3 space-y-2 text-sm text-espresso">
            <li>
              <Link to="/services" className="hover:text-roseDark">
                Services Menu
              </Link>
            </li>
            <li>
              <Link to="/stylists" className="hover:text-roseDark">
                Our Stylists
              </Link>
            </li>
            <li>
              <Link to="/book" className="hover:text-roseDark">
                Book Appointment
              </Link>
            </li>
            <li>
              <Link to="/contact" className="hover:text-roseDark">
                Contact &amp; Hours
              </Link>
            </li>
          </ul>
        </div>

        <div>
          <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-taupe">
            Portals
          </h3>
          <ul className="mt-3 space-y-2 text-sm text-espresso">
            <li>
              <Link to="/login" className="hover:text-roseDark">
                Customer Sign In
              </Link>
            </li>
            <li>
              <Link to="/register" className="hover:text-roseDark">
                Create Account
              </Link>
            </li>
            <li>
              <Link to="/admin/login" className="hover:text-roseDark">
                Admin &amp; Staff Portal
              </Link>
            </li>
          </ul>
        </div>
      </div>

      <div className="border-t border-sand py-5 text-center text-xs text-taupe">
        © {new Date().getFullYear()} SalonEase. All rights reserved.
      </div>
    </footer>
  );
}
