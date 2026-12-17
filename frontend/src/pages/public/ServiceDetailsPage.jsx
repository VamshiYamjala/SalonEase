import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Clock, Home, Sparkles, UserCheck } from 'lucide-react';
import Card from '../../components/common/Card';
import { fetchServiceById, fetchStaff } from '../../services/catalogService';

export default function ServiceDetailsPage() {
  const { id } = useParams();
  const [service, setService] = useState(null);
  const [stylists, setStylists] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([fetchServiceById(id), fetchStaff({ serviceId: id })])
      .then(([svcRes, staffRes]) => {
        if (!active) return;
        setService(svcRes?.data || null);
        setStylists(staffRes?.data || []);
      })
      .catch((err) => {
        if (active) setError(err?.message || 'Service not found.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id]);

  if (loading) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16 text-sm text-taupe">
        Loading service details...
      </div>
    );
  }

  if (error || !service) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16">
        <Card>
          <p className="text-sm text-roseDark">{error || 'Service not found.'}</p>
          <Link to="/services" className="mt-4 inline-flex items-center gap-2 text-sm font-medium text-charcoal underline">
            <ArrowLeft className="h-4 w-4" /> Back to Services
          </Link>
        </Card>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-12 sm:px-6 lg:px-8">
      <Link to="/services" className="inline-flex items-center gap-2 text-sm text-taupe hover:text-charcoal">
        <ArrowLeft className="h-4 w-4" /> Back to Services Menu
      </Link>

      <Card className="mt-6 p-8">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-sand px-3.5 py-1 text-xs font-medium text-espresso">
            <Sparkles className="h-3.5 w-3.5 text-goldAccent" />
            {service.categoryName}
          </span>
          {service.homeServiceAvailable && (
            <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-3.5 py-1 text-xs font-medium text-emerald-800">
              <Home className="h-3.5 w-3.5" /> Available for Home Service
            </span>
          )}
        </div>

        <h1 className="mt-4 text-4xl font-semibold text-charcoal">{service.name}</h1>
        <p className="mt-4 text-base leading-relaxed text-taupe">{service.description}</p>

        <div className="mt-8 grid gap-4 rounded-2xl border border-sand bg-cream/70 p-6 sm:grid-cols-3">
          <div>
            <p className="text-xs uppercase tracking-wider text-taupe">Price</p>
            <p className="mt-1 text-2xl font-semibold text-charcoal">
              ₹{Number(service.price).toLocaleString('en-IN')}
            </p>
          </div>
          <div>
            <p className="text-xs uppercase tracking-wider text-taupe">Session Duration</p>
            <p className="mt-1 flex items-center gap-1.5 text-xl font-semibold text-charcoal">
              <Clock className="h-4 w-4 text-goldAccent" />
              {service.durationMinutes} mins
            </p>
          </div>
          <div>
            <p className="text-xs uppercase tracking-wider text-taupe">Prep Buffer</p>
            <p className="mt-1 text-xl font-semibold text-charcoal">
              {service.bufferMinutes} mins
            </p>
          </div>
        </div>

        <div className="mt-8">
          <Link
            to={`/book?serviceId=${service.id}`}
            className="inline-flex items-center rounded-full bg-charcoal px-8 py-3 text-sm font-medium text-ivory shadow-soft transition hover:bg-espresso"
          >
            Book This Service
          </Link>
        </div>

        <div className="mt-10 border-t border-sand pt-8">
          <h2 className="text-2xl font-semibold text-charcoal">Qualified Stylists</h2>
          {stylists.length === 0 ? (
            <p className="mt-2 text-sm text-taupe">
              No stylists are currently assigned to this service yet.
            </p>
          ) : (
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              {stylists.map((st) => (
                <div key={st.id} className="flex items-start gap-3 rounded-xl border border-sand bg-cream/50 p-4">
                  <UserCheck className="mt-0.5 h-5 w-5 text-goldAccent" />
                  <div>
                    <p className="font-medium text-charcoal">{st.displayName}</p>
                    <p className="text-xs text-taupe">
                      {st.title || 'Stylist'} · {st.experienceYears} yrs experience
                    </p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </Card>
    </div>
  );
}
