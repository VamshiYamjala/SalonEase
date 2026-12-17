import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Clock, Home, Search, Sparkles } from 'lucide-react';
import Card from '../../components/common/Card';
import { fetchCategories, fetchServices } from '../../services/catalogService';

export default function ServicesPage() {
  const [categories, setCategories] = useState([]);
  const [services, setServices] = useState([]);
  const [selectedCategoryId, setSelectedCategoryId] = useState('');
  const [search, setSearch] = useState('');
  const [homeOnly, setHomeOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchCategories()
      .then((res) => setCategories(res?.data || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    const params = {};
    if (selectedCategoryId) params.categoryId = selectedCategoryId;
    if (homeOnly) params.homeServiceOnly = true;
    if (search.trim()) params.search = search.trim();

    fetchServices(params)
      .then((res) => {
        if (active) setServices(res?.data || []);
      })
      .catch((err) => {
        if (active) setError(err?.message || 'Could not load salon services.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [selectedCategoryId, homeOnly, search]);

  return (
    <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
      <div className="max-w-2xl">
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          Curated Treatments
        </p>
        <h1 className="mt-2 text-4xl font-semibold text-charcoal">Services Menu</h1>
        <p className="mt-2 text-sm text-taupe">
          Transparent INR pricing, accurate session durations, and optional at-home service across approved Bengaluru areas.
        </p>
      </div>

      <div className="mt-8 flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => setSelectedCategoryId('')}
            className={`rounded-full px-4 py-1.5 text-xs font-medium transition ${
              selectedCategoryId === ''
                ? 'bg-charcoal text-ivory'
                : 'border border-sand bg-ivory text-espresso hover:border-goldAccent'
            }`}
          >
            All Categories
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              type="button"
              onClick={() => setSelectedCategoryId(String(cat.id))}
              className={`rounded-full px-4 py-1.5 text-xs font-medium transition ${
                selectedCategoryId === String(cat.id)
                  ? 'bg-charcoal text-ivory'
                  : 'border border-sand bg-ivory text-espresso hover:border-goldAccent'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-taupe" />
            <input
              type="search"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search services..."
              aria-label="Search services"
              className="rounded-full border border-sand bg-ivory py-2 pl-9 pr-4 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
            />
          </div>
          <label className="inline-flex cursor-pointer items-center gap-2 rounded-full border border-sand bg-ivory px-4 py-2 text-xs font-medium text-espresso">
            <input
              type="checkbox"
              checked={homeOnly}
              onChange={(e) => setHomeOnly(e.target.checked)}
              className="accent-charcoal"
            />
            <span>Home Service Only</span>
          </label>
        </div>
      </div>

      {error && (
        <div role="alert" className="mt-8 rounded-xl border border-roseAccent/40 bg-roseAccent/10 p-4 text-sm text-roseDark">
          {error}
        </div>
      )}

      {loading ? (
        <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((n) => (
            <Card key={n} className="h-52 animate-pulse bg-sand/30" />
          ))}
        </div>
      ) : services.length === 0 ? (
        <Card className="mt-10 text-center">
          <p className="text-sm text-taupe">No services matched your current filter.</p>
        </Card>
      ) : (
        <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {services.map((service) => (
            <Card key={service.id} className="flex flex-col justify-between hover:-translate-y-0.5">
              <div>
                <div className="flex items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-1 rounded-full bg-sand/70 px-3 py-1 text-[11px] font-medium text-espresso">
                    <Sparkles className="h-3 w-3 text-goldAccent" />
                    {service.categoryName}
                  </span>
                  {service.homeServiceAvailable && (
                    <span className="inline-flex items-center gap-1 text-[11px] font-medium text-emerald-800">
                      <Home className="h-3 w-3" />
                      At-Home
                    </span>
                  )}
                </div>
                <h2 className="mt-4 text-2xl font-semibold text-charcoal">
                  {service.name}
                </h2>
                <p className="mt-2 line-clamp-3 text-sm leading-relaxed text-taupe">
                  {service.description}
                </p>
              </div>

              <div className="mt-6 border-t border-sand pt-4">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-lg font-semibold text-charcoal">
                      ₹{Number(service.price).toLocaleString('en-IN')}
                    </p>
                    <p className="flex items-center gap-1 text-xs text-taupe">
                      <Clock className="h-3.5 w-3.5" />
                      {service.durationMinutes} mins
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Link
                      to={`/services/${service.id}`}
                      className="rounded-full border border-sand px-3.5 py-1.5 text-xs font-medium text-charcoal hover:border-goldAccent"
                    >
                      Details
                    </Link>
                    <Link
                      to={`/book?serviceId=${service.id}`}
                      className="rounded-full bg-charcoal px-4 py-1.5 text-xs font-medium text-ivory hover:bg-espresso"
                    >
                      Book
                    </Link>
                  </div>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
