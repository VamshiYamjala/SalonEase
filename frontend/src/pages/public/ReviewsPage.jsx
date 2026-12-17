import { useEffect, useState } from 'react';
import { Star } from 'lucide-react';
import Card from '../../components/common/Card';
import { fetchReviews } from '../../services/reviewService';

export default function ReviewsPage() {
  const [reviews, setReviews] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchReviews()
      .then((res) => setReviews(res?.data || []))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8">
      <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">Verified Guest Stories</p>
      <h1 className="mt-2 text-4xl font-semibold text-charcoal">Client Reviews</h1>
      <p className="mt-2 text-sm text-taupe">
        Reviews are submitted exclusively by guests after completing an appointment.
      </p>

      {loading ? (
        <p className="mt-8 text-sm text-taupe">Loading reviews...</p>
      ) : reviews.length === 0 ? (
        <Card className="mt-8 text-center">
          <p className="text-sm text-taupe">No client reviews have been published yet.</p>
        </Card>
      ) : (
        <div className="mt-8 grid gap-5 md:grid-cols-2">
          {reviews.map((rev) => (
            <Card key={rev.id}>
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-1 text-goldAccent">
                  {Array.from({ length: rev.rating }).map((_, idx) => (
                    <Star key={idx} className="h-4 w-4 fill-current" />
                  ))}
                </div>
                <span className="text-xs text-taupe">Stylist: {rev.stylistName}</span>
              </div>
              <p className="mt-3 text-sm leading-relaxed text-espresso">
                {rev.comment || 'Rated ' + rev.rating + ' out of 5.'}
              </p>
              <p className="mt-4 text-xs font-medium text-charcoal">— {rev.customerName}</p>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
