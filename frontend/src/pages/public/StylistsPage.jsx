import { useEffect, useState } from 'react';
import { Award, Home, Scissors } from 'lucide-react';
import Card from '../../components/common/Card';
import { fetchStaff } from '../../services/catalogService';

export default function StylistsPage() {
  const [stylists, setStylists] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    fetchStaff()
      .then((res) => {
        if (active) setStylists(res?.data || []);
      })
      .catch((err) => {
        if (active) setError(err?.message || 'Unable to load stylists.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
      <div className="max-w-2xl">
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          Artisans &amp; Specialists
        </p>
        <h1 className="mt-2 text-4xl font-semibold text-charcoal">Our Stylists</h1>
        <p className="mt-2 text-sm text-taupe">
          Each stylist maintains certified specializations and dedicated schedules for both in-salon and home rituals.
        </p>
      </div>

      {error && (
        <div role="alert" className="mt-8 rounded-xl border border-roseAccent/40 bg-roseAccent/10 p-4 text-sm text-roseDark">
          {error}
        </div>
      )}

      {loading ? (
        <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((n) => (
            <Card key={n} className="h-56 animate-pulse bg-sand/30" />
          ))}
        </div>
      ) : stylists.length === 0 ? (
        <Card className="mt-10 text-center">
          <p className="text-sm text-taupe">
            Stylist profiles will appear here once added by the salon administrator.
          </p>
        </Card>
      ) : (
        <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {stylists.map((stylist) => (
            <Card key={stylist.id}>
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="text-2xl font-semibold text-charcoal">
                    {stylist.displayName}
                  </h2>
                  <p className="text-xs font-medium text-roseDark">
                    {stylist.title || 'Salon Specialist'}
                  </p>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-sand px-3 py-1 text-xs font-medium text-espresso">
                  <Award className="h-3.5 w-3.5 text-goldAccent" />
                  {stylist.experienceYears} yrs
                </span>
              </div>

              {stylist.bio && (
                <p className="mt-3 text-sm leading-relaxed text-taupe">{stylist.bio}</p>
              )}

              {stylist.homeServiceEnabled && (
                <p className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-emerald-800">
                  <Home className="h-3.5 w-3.5" /> Available for home service
                </p>
              )}

              <div className="mt-4 border-t border-sand pt-4">
                <p className="text-[11px] font-semibold uppercase tracking-wider text-taupe">
                  Specializations
                </p>
                <div className="mt-2 flex flex-wrap gap-1.5">
                  {(stylist.services || []).map((svc) => (
                    <span
                      key={svc.id}
                      className="inline-flex items-center gap-1 rounded-full border border-sand bg-cream px-2.5 py-1 text-xs text-espresso"
                    >
                      <Scissors className="h-3 w-3 text-goldAccent" />
                      {svc.name}
                    </span>
                  ))}
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
