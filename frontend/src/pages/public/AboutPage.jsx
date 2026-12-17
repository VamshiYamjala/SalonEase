import { Award, HeartHandshake, ShieldCheck } from 'lucide-react';
import Card from '../../components/common/Card';

export default function AboutPage() {
  return (
    <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8">
      <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">Our Philosophy</p>
      <h1 className="mt-2 text-4xl font-semibold text-charcoal">About SalonEase</h1>
      <p className="mt-4 max-w-3xl text-base leading-relaxed text-taupe">
        SalonEase was crafted to bring calm predictability to salon and at-home beauty appointments. From verified stylist schedules and transparent treatment pricing to manual UPI advance verification, every detail is engineered for trust.
      </p>

      <div className="mt-10 grid gap-6 md:grid-cols-3">
        <Card>
          <Award className="h-6 w-6 text-goldAccent" />
          <h2 className="mt-4 text-2xl font-semibold text-charcoal">Curated Artisans</h2>
          <p className="mt-2 text-sm text-taupe">
            Every stylist is assigned strictly to services they are certified to perform, with live leave and break management.
          </p>
        </Card>
        <Card>
          <ShieldCheck className="h-6 w-6 text-goldAccent" />
          <h2 className="mt-4 text-2xl font-semibold text-charcoal">Verified Payments</h2>
          <p className="mt-2 text-sm text-taupe">
            Unique per-attempt UPI QR codes for your 20% advance ensure zero guesswork and full auditability.
          </p>
        </Card>
        <Card>
          <HeartHandshake className="h-6 w-6 text-goldAccent" />
          <h2 className="mt-4 text-2xl font-semibold text-charcoal">At-Home Comfort</h2>
          <p className="mt-2 text-sm text-taupe">
            Select home service in supported Bengaluru neighborhoods with clear travel buffers and upfront fees.
          </p>
        </Card>
      </div>
    </div>
  );
}
