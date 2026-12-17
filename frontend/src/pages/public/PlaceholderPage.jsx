import Card from '../../components/common/Card';

export default function PlaceholderPage({ title, description }) {
  return (
    <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:px-8">
      <Card>
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          SalonEase Platform
        </p>
        <h1 className="mt-2 text-3xl font-semibold text-charcoal">{title}</h1>
        <p className="mt-3 text-sm leading-relaxed text-taupe">{description}</p>
      </Card>
    </div>
  );
}
