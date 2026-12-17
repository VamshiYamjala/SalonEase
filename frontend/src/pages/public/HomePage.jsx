import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck, Home, ShieldCheck, Sparkles, CheckCircle2, AlertCircle } from 'lucide-react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { fetchBackendHealth } from '../../services/healthService';

const pillars = [
  {
    icon: Sparkles,
    title: 'Multi-Service Scheduling',
    description:
      'Combine haircuts, spa rituals, facials, and grooming into one seamless appointment with accurate duration calculation.',
  },
  {
    icon: Home,
    title: 'Salon or At-Home Care',
    description:
      'Book an in-studio chair or request certified stylists at your doorstep across approved service areas.',
  },
  {
    icon: ShieldCheck,
    title: 'Verified 20% UPI Advance',
    description:
      'Reserve your slot with a 5-minute hold and a unique UPI QR code. Every advance payment is manually verified for security.',
  },
  {
    icon: CalendarCheck,
    title: 'Concurrency-Safe Slots',
    description:
      'Server-side availability checks and database locking ensure your confirmed stylist slot is exclusively yours.',
  },
];

export default function HomePage() {
  const [health, setHealth] = useState({ status: 'checking', message: 'Connecting to backend...' });

  useEffect(() => {
    let active = true;
    fetchBackendHealth()
      .then((res) => {
        if (!active) return;
        setHealth({
          status: 'connected',
          message: `Backend ${res?.data?.status || 'UP'} · Database ${res?.data?.database || 'CONNECTED'}`,
        });
      })
      .catch(() => {
        if (!active) return;
        setHealth({
          status: 'offline',
          message: 'Backend health endpoint unreachable (start Spring Boot on :8080)',
        });
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div>
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <span className="inline-flex items-center gap-2 rounded-full border border-goldAccent/40 bg-goldSoft/40 px-4 py-1.5 text-xs font-semibold uppercase tracking-widest text-espresso">
              Bespoke Salon &amp; Home Beauty Studio
            </span>
            <h1 className="mt-6 text-4xl font-semibold leading-tight text-charcoal sm:text-5xl lg:text-6xl">
              Effortless salon rituals, tailored to your schedule.
            </h1>
            <p className="mt-5 max-w-2xl text-base leading-relaxed text-taupe sm:text-lg">
              Select multiple treatments, pick your preferred stylist or auto-assign
              the best match, and lock in your slot with a transparent 20% UPI
              advance.
            </p>
            <div className="mt-8 flex flex-wrap items-center gap-4">
              <Link to="/book">
                <Button variant="primary" className="px-8 py-3 text-base">
                  Book Appointment
                </Button>
              </Link>
              <Link to="/services">
                <Button variant="secondary" className="px-8 py-3 text-base">
                  Explore Services
                </Button>
              </Link>
            </div>

            <div className="mt-8 inline-flex items-center gap-2 rounded-full border border-sand bg-ivory px-4 py-2 text-xs text-espresso">
              {health.status === 'connected' ? (
                <CheckCircle2 className="h-4 w-4 text-emerald-700" />
              ) : (
                <AlertCircle className="h-4 w-4 text-amber-700" />
              )}
              <span>{health.message}</span>
            </div>
          </div>

          <div className="lg:col-span-5">
            <Card className="bg-gradient-to-br from-ivory to-sand/60 p-8">
              <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
                How Booking Works
              </p>
              <ol className="mt-5 space-y-4 text-sm text-espresso">
                <li className="flex gap-3">
                  <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-charcoal text-xs font-semibold text-ivory">
                    1
                  </span>
                  <span>Choose one or more salon or home services with clear pricing &amp; duration.</span>
                </li>
                <li className="flex gap-3">
                  <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-charcoal text-xs font-semibold text-ivory">
                    2
                  </span>
                  <span>Pick a stylist and available slot — held exclusively for 5 minutes.</span>
                </li>
                <li className="flex gap-3">
                  <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-charcoal text-xs font-semibold text-ivory">
                    3
                  </span>
                  <span>Pay 20% advance via unique UPI QR and submit your transaction reference.</span>
                </li>
                <li className="flex gap-3">
                  <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-charcoal text-xs font-semibold text-ivory">
                    4
                  </span>
                  <span>Receive confirmation upon admin verification; settle the balance after service.</span>
                </li>
              </ol>
            </Card>
          </div>
        </div>
      </section>

      <section className="border-t border-sand bg-ivory/70 py-16">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl">
            <h2 className="text-3xl font-semibold text-charcoal">
              Crafted for reliability and calm
            </h2>
            <p className="mt-2 text-sm text-taupe">
              Every step of the SalonEase experience is backed by real-time
              availability validation and audited payment verification.
            </p>
          </div>

          <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {pillars.map(({ icon: Icon, title, description }) => (
              <Card key={title} className="hover:-translate-y-0.5">
                <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-sand text-espresso">
                  <Icon className="h-5 w-5" />
                </span>
                <h3 className="mt-4 text-xl font-semibold text-charcoal">{title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-taupe">{description}</p>
              </Card>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}
