import { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Calendar, CheckCircle2, Clock, Home, MapPin, Scissors, UserCheck } from 'lucide-react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { fetchServices, fetchStaff } from '../../services/catalogService';
import {
  createBookingHold,
  fetchAvailability,
  fetchServiceAreas,
} from '../../services/bookingService';

function formatLocalDate(dateObj) {
  const year = dateObj.getFullYear();
  const month = String(dateObj.getMonth() + 1).padStart(2, '0');
  const day = String(dateObj.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export default function BookAppointmentPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const initialServiceId = searchParams.get('serviceId');
  const [services, setServices] = useState([]);
  const [stylists, setStylists] = useState([]);
  const [areas, setAreas] = useState([]);

  const [selectedServiceIds, setSelectedServiceIds] = useState(
    initialServiceId ? [Number(initialServiceId)] : []
  );
  const [bookingType, setBookingType] = useState('SALON');
  const [serviceAreaId, setServiceAreaId] = useState('');
  const [stylistId, setStylistId] = useState('');
  const [date, setDate] = useState(() => {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return formatLocalDate(d);
  });

  const [availability, setAvailability] = useState(null);
  const [selectedSlot, setSelectedSlot] = useState(null);
  const [loadingSlots, setLoadingSlots] = useState(false);

  const [address, setAddress] = useState({
    flatHouseNo: '',
    street: '',
    landmark: '',
    contactPhone: '',
    instructions: '',
  });
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const submittingRef = useRef(false);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([fetchServices(), fetchServiceAreas()])
      .then(([svcRes, areaRes]) => {
        setServices(svcRes?.data || []);
        const loadedAreas = areaRes?.data || [];
        setAreas(loadedAreas);
        if (loadedAreas.length > 0) {
          setServiceAreaId(String(loadedAreas[0].id));
        }
      })
      .catch(() => setError('Unable to load booking catalog.'));
  }, []);

  useEffect(() => {
    if (selectedServiceIds.length === 0) {
      setStylists([]);
      return;
    }
    fetchStaff({
      serviceIds: selectedServiceIds,
      homeServiceOnly: bookingType === 'HOME_SERVICE',
    })
      .then((res) => {
        const eligible = res?.data || [];
        setStylists(eligible);
        if (stylistId && !eligible.some((s) => String(s.id) === stylistId)) {
          setStylistId('');
        }
      })
      .catch(() => {});
  }, [selectedServiceIds, bookingType]);

  useEffect(() => {
    if (selectedServiceIds.length === 0 || !date) {
      setAvailability(null);
      setSelectedSlot(null);
      return;
    }
    if (bookingType === 'HOME_SERVICE' && !serviceAreaId) {
      setAvailability(null);
      return;
    }

    let active = true;
    setLoadingSlots(true);
    setError('');
    setSelectedSlot(null);

    const params = {
      date,
      serviceIds: selectedServiceIds,
      bookingType,
    };
    if (stylistId) params.stylistId = Number(stylistId);
    if (bookingType === 'HOME_SERVICE' && serviceAreaId) {
      params.serviceAreaId = Number(serviceAreaId);
    }

    fetchAvailability(params)
      .then((res) => {
        if (active) setAvailability(res?.data || null);
      })
      .catch((err) => {
        if (active) {
          setAvailability(null);
          setError(err?.message || 'Could not check availability.');
        }
      })
      .finally(() => {
        if (active) setLoadingSlots(false);
      });

    return () => {
      active = false;
    };
  }, [selectedServiceIds, stylistId, bookingType, serviceAreaId, date]);

  const filteredServices = useMemo(() => {
    if (bookingType === 'HOME_SERVICE') {
      return services.filter((s) => s.homeServiceAvailable);
    }
    return services;
  }, [services, bookingType]);

  const toggleService = (id) => {
    setSelectedServiceIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const handleBookingTypeChange = (nextType) => {
    setBookingType(nextType);
    if (nextType === 'HOME_SERVICE') {
      const homeAllowed = new Set(
        services.filter((s) => s.homeServiceAvailable).map((s) => s.id)
      );
      setSelectedServiceIds((prev) => prev.filter((id) => homeAllowed.has(id)));
    }
  };

  const handleCreateHold = async (e) => {
    e.preventDefault();
    if (submittingRef.current) return;
    if (!selectedSlot) {
      setError('Please select an available appointment time slot.');
      return;
    }
    if (bookingType === 'HOME_SERVICE' && (!address.flatHouseNo.trim() || !address.street.trim() || !address.contactPhone.trim())) {
      setError('Please enter flat/house number, street, and contact phone for home service.');
      return;
    }

    submittingRef.current = true;
    setSubmitting(true);
    setError('');
    try {
      const payload = {
        serviceIds: selectedServiceIds,
        stylistId: stylistId ? Number(stylistId) : null,
        bookingType,
        appointmentStart: selectedSlot.appointmentStartUtc,
        serviceAreaId: bookingType === 'HOME_SERVICE' ? Number(serviceAreaId) : null,
        homeServiceAddress: bookingType === 'HOME_SERVICE' ? address : null,
        notes,
      };
      const res = await createBookingHold(payload);
      const created = res?.data;
      if (!created?.id) {
        throw new Error('Booking reservation succeeded without a booking ID. Please check My Appointments.');
      }
      navigate(`/bookings/${created.id}/pay`);
    } catch (err) {
      setError(err?.message || 'Could not reserve slot. Please choose another time.');
    } finally {
      submittingRef.current = false;
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="max-w-2xl">
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          Reserve Your Ritual
        </p>
        <h1 className="mt-2 text-4xl font-semibold text-charcoal">Book Appointment</h1>
        <p className="mt-2 text-sm text-taupe">
          Select one or more services, choose in-salon or home care, and reserve a 5-minute slot hold with a 20% UPI advance.
        </p>
      </div>

      {error && (
        <div role="alert" className="mt-6 rounded-xl border border-roseAccent/40 bg-roseAccent/10 px-4 py-3 text-sm text-roseDark">
          {error}
        </div>
      )}

      <form onSubmit={handleCreateHold} className="mt-8 grid gap-8 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-8">
          {/* Step 1: Location Mode */}
          <Card>
            <h2 className="text-2xl font-semibold text-charcoal">1. Service Location</h2>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              <button
                type="button"
                onClick={() => handleBookingTypeChange('SALON')}
                className={`flex items-center gap-3 rounded-2xl border p-4 text-left transition ${
                  bookingType === 'SALON'
                    ? 'border-charcoal bg-charcoal text-ivory'
                    : 'border-sand bg-cream/60 text-charcoal hover:border-goldAccent'
                }`}
              >
                <Scissors className="h-5 w-5 shrink-0" />
                <div>
                  <p className="text-sm font-semibold">In-Salon Studio</p>
                  <p className="text-xs opacity-80">Indiranagar Flagship Studio</p>
                </div>
              </button>
              <button
                type="button"
                onClick={() => handleBookingTypeChange('HOME_SERVICE')}
                className={`flex items-center gap-3 rounded-2xl border p-4 text-left transition ${
                  bookingType === 'HOME_SERVICE'
                    ? 'border-charcoal bg-charcoal text-ivory'
                    : 'border-sand bg-cream/60 text-charcoal hover:border-goldAccent'
                }`}
              >
                <Home className="h-5 w-5 shrink-0" />
                <div>
                  <p className="text-sm font-semibold">At-Home Service</p>
                  <p className="text-xs opacity-80">Stylist visits your doorstep</p>
                </div>
              </button>
            </div>
          </Card>

          {/* Step 2: Select Multiple Services */}
          <Card>
            <h2 className="text-2xl font-semibold text-charcoal">2. Select Services</h2>
            <p className="mt-1 text-xs text-taupe">
              Pick one or more treatments. Total duration and 20% advance are computed by the server.
            </p>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              {filteredServices.map((svc) => {
                const selected = selectedServiceIds.includes(svc.id);
                return (
                  <button
                    key={svc.id}
                    type="button"
                    onClick={() => toggleService(svc.id)}
                    className={`flex items-start justify-between gap-3 rounded-xl border p-4 text-left transition ${
                      selected
                        ? 'border-charcoal bg-sand/60'
                        : 'border-sand bg-cream/40 hover:border-goldAccent'
                    }`}
                  >
                    <div>
                      <p className="text-sm font-semibold text-charcoal">{svc.name}</p>
                      <p className="mt-1 text-xs text-taupe">
                        ₹{Number(svc.price).toLocaleString('en-IN')} · {svc.durationMinutes} mins
                      </p>
                    </div>
                    {selected && <CheckCircle2 className="h-5 w-5 shrink-0 text-charcoal" />}
                  </button>
                );
              })}
            </div>
          </Card>

          {/* Step 3: Home Service Area & Address */}
          {bookingType === 'HOME_SERVICE' && (
            <Card>
              <h2 className="flex items-center gap-2 text-2xl font-semibold text-charcoal">
                <MapPin className="h-5 w-5 text-goldAccent" />
                Home-Service Area &amp; Address
              </h2>
              <div className="mt-4 space-y-4">
                <div>
                  <label className="block text-xs font-medium text-espresso">Serviceable Area</label>
                  <select
                    value={serviceAreaId}
                    onChange={(e) => setServiceAreaId(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                  >
                    {areas.map((a) => (
                      <option key={a.id} value={a.id}>
                        {a.areaName}, {a.city} ({a.postalCode}) — ₹{a.baseCharge} fee · Min ₹{a.minBookingAmount}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="grid gap-3 sm:grid-cols-2">
                  <input
                    type="text"
                    placeholder="Flat / House No. *"
                    value={address.flatHouseNo}
                    onChange={(e) => setAddress({ ...address, flatHouseNo: e.target.value })}
                    className="rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                  />
                  <input
                    type="text"
                    placeholder="Contact Phone *"
                    value={address.contactPhone}
                    onChange={(e) => setAddress({ ...address, contactPhone: e.target.value })}
                    className="rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                  />
                </div>
                <input
                  type="text"
                  placeholder="Street / Apartment / Building *"
                  value={address.street}
                  onChange={(e) => setAddress({ ...address, street: e.target.value })}
                  className="w-full rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                />
                <div className="grid gap-3 sm:grid-cols-2">
                  <input
                    type="text"
                    placeholder="Landmark (optional)"
                    value={address.landmark}
                    onChange={(e) => setAddress({ ...address, landmark: e.target.value })}
                    className="rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                  />
                  <input
                    type="text"
                    placeholder="Entry / parking instructions"
                    value={address.instructions}
                    onChange={(e) => setAddress({ ...address, instructions: e.target.value })}
                    className="rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                  />
                </div>
              </div>
            </Card>
          )}

          {/* Step 4: Stylist, Date & Time */}
          <Card>
            <h2 className="text-2xl font-semibold text-charcoal">3. Stylist, Date &amp; Time</h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div>
                <label className="flex items-center gap-1.5 text-xs font-medium text-espresso">
                  <UserCheck className="h-3.5 w-3.5" /> Preferred Stylist
                </label>
                <select
                  value={stylistId}
                  onChange={(e) => setStylistId(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                >
                  <option value="">Auto-Assign Best Available Stylist</option>
                  {stylists.map((st) => (
                    <option key={st.id} value={st.id}>
                      {st.displayName} ({st.title || 'Stylist'})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="flex items-center gap-1.5 text-xs font-medium text-espresso">
                  <Calendar className="h-3.5 w-3.5" /> Appointment Date
                </label>
                <input
                  type="date"
                  value={date}
                  min={formatLocalDate(new Date())}
                  onChange={(e) => setDate(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2.5 text-sm"
                />
              </div>
            </div>

            <div className="mt-5">
              <p className="flex items-center gap-1.5 text-xs font-medium text-espresso">
                <Clock className="h-3.5 w-3.5" /> Available Start Times
              </p>
              {selectedServiceIds.length === 0 ? (
                <p className="mt-2 text-xs text-taupe">Select at least one service to view available slots.</p>
              ) : loadingSlots ? (
                <p className="mt-2 text-xs text-taupe">Checking live stylist availability...</p>
              ) : stylists.length === 0 ? (
                <p className="mt-2 text-xs text-roseDark">
                  No stylists are currently assigned to the selected service(s). Try choosing another service or contact the salon admin.
                </p>
              ) : !availability || availability.slots.length === 0 ? (
                <p className="mt-2 text-xs text-roseDark">
                  No available slots found for this combination on {date}. Try another date or auto-assign stylist.
                </p>
              ) : (
                <div className="mt-3 grid grid-cols-3 gap-2 sm:grid-cols-5">
                  {availability.slots.map((slot) => {
                    const active = selectedSlot?.appointmentStartUtc === slot.appointmentStartUtc;
                    return (
                      <button
                        key={slot.appointmentStartUtc}
                        type="button"
                        onClick={() => setSelectedSlot(slot)}
                        className={`rounded-xl border px-3 py-2 text-xs font-medium transition ${
                          active
                            ? 'border-charcoal bg-charcoal text-ivory'
                            : 'border-sand bg-cream/60 text-charcoal hover:border-goldAccent'
                        }`}
                      >
                        {slot.startTime}
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            <div className="mt-5">
              <label className="block text-xs font-medium text-espresso">Booking Notes (optional)</label>
              <textarea
                rows={2}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Any hair, skin, or allergy preferences..."
                className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
              />
            </div>
          </Card>
        </div>

        {/* Summary Sidebar */}
        <div className="lg:col-span-4">
          <Card className="sticky top-24">
            <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
              Booking Summary
            </p>
            <h2 className="mt-1 text-2xl font-semibold text-charcoal">Quote Breakdown</h2>

            {!availability ? (
              <p className="mt-4 text-sm text-taupe">
                Choose your services and date to calculate total duration and 20% advance.
              </p>
            ) : (
              <div className="mt-5 space-y-3 text-sm">
                <div className="flex justify-between text-taupe">
                  <span>Session Duration</span>
                  <span className="font-medium text-charcoal">
                    {availability.totalServiceDurationMinutes} mins
                  </span>
                </div>
                <div className="flex justify-between text-taupe">
                  <span>Services Subtotal</span>
                  <span className="font-medium text-charcoal">
                    ₹{Number(availability.subtotal).toLocaleString('en-IN')}
                  </span>
                </div>
                {Number(availability.homeServiceFee) > 0 && (
                  <div className="flex justify-between text-taupe">
                    <span>Home-Service Charge</span>
                    <span className="font-medium text-charcoal">
                      ₹{Number(availability.homeServiceFee).toLocaleString('en-IN')}
                    </span>
                  </div>
                )}
                <div className="flex justify-between border-t border-sand pt-3 font-semibold text-charcoal">
                  <span>Total Amount</span>
                  <span>₹{Number(availability.totalAmount).toLocaleString('en-IN')}</span>
                </div>
                <div className="rounded-xl bg-sand/50 p-3">
                  <div className="flex justify-between font-semibold text-charcoal">
                    <span>20% Advance Due Now</span>
                    <span>₹{Number(availability.advanceRequired).toLocaleString('en-IN')}</span>
                  </div>
                  <div className="mt-1 flex justify-between text-xs text-taupe">
                    <span>Remaining Balance (after service)</span>
                    <span>₹{Number(availability.balanceDue).toLocaleString('en-IN')}</span>
                  </div>
                </div>

                {selectedSlot && (
                  <p className="text-xs text-emerald-800">
                    Selected slot: {date} · {selectedSlot.startTime} – {selectedSlot.endTime}
                  </p>
                )}

                <Button
                  type="submit"
                  disabled={submitting || !selectedSlot}
                  className="mt-4 w-full py-3"
                >
                  {submitting ? 'Reserving 5-Min Hold...' : 'Reserve Slot & Pay 20% Advance'}
                </Button>
                <p className="text-center text-[11px] text-taupe">
                  Your slot will be held for 5 minutes while you complete UPI payment.
                </p>
              </div>
            )}
          </Card>
        </div>
      </form>
    </div>
  );
}
