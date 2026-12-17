import { useEffect, useState } from 'react';
import { Clock, Mail, MapPin, Phone } from 'lucide-react';
import Card from '../../components/common/Card';
import { fetchServiceAreas } from '../../services/bookingService';

export default function ContactPage() {
  const [areas, setAreas] = useState([]);

  useEffect(() => {
    fetchServiceAreas()
      .then((res) => setAreas(res?.data || []))
      .catch(() => {});
  }, []);

  return (
    <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8">
      <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">Visit Or Reach Us</p>
      <h1 className="mt-2 text-4xl font-semibold text-charcoal">Contact &amp; Studio Hours</h1>

      <div className="mt-8 grid gap-6 md:grid-cols-2">
        <Card className="space-y-4">
          <h2 className="text-2xl font-semibold text-charcoal">Indiranagar Flagship Studio</h2>
          <p className="flex items-start gap-2.5 text-sm text-espresso">
            <MapPin className="mt-0.5 h-4 w-4 text-goldAccent" />
            <span>12th Main Road, Indiranagar, Bengaluru 560038</span>
          </p>
          <p className="flex items-center gap-2.5 text-sm text-espresso">
            <Phone className="h-4 w-4 text-goldAccent" />
            <span>+91 80 4123 9000</span>
          </p>
          <p className="flex items-center gap-2.5 text-sm text-espresso">
            <Mail className="h-4 w-4 text-goldAccent" />
            <span>concierge@salonease.local</span>
          </p>
          <p className="flex items-center gap-2.5 text-sm text-espresso">
            <Clock className="h-4 w-4 text-goldAccent" />
            <span>Monday – Saturday · 09:00 AM – 09:00 PM</span>
          </p>
        </Card>

        <Card>
          <h2 className="text-2xl font-semibold text-charcoal">Home-Service Zones</h2>
          <p className="mt-1 text-xs text-taupe">Active Bengaluru areas &amp; standard home-service fees</p>
          <div className="mt-4 divide-y divide-sand text-sm">
            {areas.length === 0 ? (
              <p className="py-4 text-taupe">Service areas load from the backend when connected.</p>
            ) : (
              areas.map((area) => (
                <div key={area.id} className="flex items-center justify-between py-2.5">
                  <div>
                    <p className="font-medium text-charcoal">{area.areaName}</p>
                    <p className="text-xs text-taupe">
                      {area.city} {area.postalCode} · Min booking ₹{area.minBookingAmount}
                    </p>
                  </div>
                  <span className="font-medium text-espresso">₹{area.baseCharge}</span>
                </div>
              ))
            )}
          </div>
        </Card>
      </div>
    </div>
  );
}
