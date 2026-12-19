import { useEffect, useState } from 'react';
import { Calendar, Plus, Trash2 } from 'lucide-react';
import AdminLayout from '../../../components/layout/AdminLayout';
import Button from '../../../components/common/Button';
import Card from '../../../components/common/Card';
import {
  adminAddStaffLeave,
  adminCreateStaff,
  adminFetchServices,
  adminFetchStaff,
  adminFetchStaffLeaves,
  adminFetchStaffSchedule,
  adminRemoveStaffLeave,
  adminUpdateStaffSchedule,
} from '../../../services/catalogService';

const dayLabels = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export default function AdminStaffPage() {
  const [staffList, setStaffList] = useState([]);
  const [services, setServices] = useState([]);
  const [selectedStaff, setSelectedStaff] = useState(null);
  const [schedule, setSchedule] = useState([]);
  const [leaves, setLeaves] = useState([]);
  const [leaveDate, setLeaveDate] = useState('');
  const [leaveReason, setLeaveReason] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const [newStaff, setNewStaff] = useState({
    fullName: '',
    email: '',
    phone: '',
    password: '',
    displayName: '',
    title: '',
    experienceYears: '3',
    homeServiceEnabled: true,
    serviceIds: [],
  });

  const loadData = async () => {
    try {
      const [staffRes, svcRes] = await Promise.all([
        adminFetchStaff(),
        adminFetchServices(),
      ]);
      setStaffList(staffRes?.data || []);
      setServices((svcRes?.data || []).filter((s) => s.active));
    } catch (err) {
      setError(err?.message || 'Failed to load staff.');
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const selectStaffForSchedule = async (staff) => {
    setSelectedStaff(staff);
    setError('');
    try {
      const [schRes, leaveRes] = await Promise.all([
        adminFetchStaffSchedule(staff.id),
        adminFetchStaffLeaves(staff.id),
      ]);
      setSchedule(schRes?.data || []);
      setLeaves(leaveRes?.data || []);
    } catch (err) {
      setError(err?.message || 'Could not load staff schedule.');
    }
  };

  const toggleService = (serviceId) => {
    setNewStaff((prev) => {
      const exists = prev.serviceIds.includes(serviceId);
      return {
        ...prev,
        serviceIds: exists
          ? prev.serviceIds.filter((id) => id !== serviceId)
          : [...prev.serviceIds, serviceId],
      };
    });
  };

  const handleCreateStaff = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await adminCreateStaff({
        ...newStaff,
        experienceYears: Number(newStaff.experienceYears || 0),
      });
      setMessage('Stylist created with default weekly schedule.');
      setNewStaff({
        fullName: '',
        email: '',
        phone: '',
        password: '',
        displayName: '',
        title: '',
        experienceYears: '3',
        homeServiceEnabled: true,
        serviceIds: [],
      });
      await loadData();
    } catch (err) {
      setError(err?.message || 'Could not create stylist.');
    }
  };

  const handleSaveSchedule = async () => {
    if (!selectedStaff) return;
    setError('');
    setMessage('');
    try {
      const res = await adminUpdateStaffSchedule(selectedStaff.id, { days: schedule });
      setSchedule(res?.data || []);
      setMessage(`Updated schedule for ${selectedStaff.displayName}.`);
    } catch (err) {
      setError(err?.message || 'Failed to update schedule.');
    }
  };

  const handleAddLeave = async (e) => {
    e.preventDefault();
    if (!selectedStaff || !leaveDate) return;
    setError('');
    try {
      await adminAddStaffLeave(selectedStaff.id, {
        leaveDate,
        fullDay: true,
        reason: leaveReason,
      });
      setLeaveDate('');
      setLeaveReason('');
      await selectStaffForSchedule(selectedStaff);
      setMessage('Leave recorded.');
    } catch (err) {
      setError(err?.message || 'Failed to add leave.');
    }
  };

  const handleDeleteLeave = async (leaveId) => {
    if (!selectedStaff) return;
    await adminRemoveStaffLeave(selectedStaff.id, leaveId);
    await selectStaffForSchedule(selectedStaff);
  };

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Staff &amp; Schedule Management</h1>
      <p className="mt-1 text-sm text-taupe">
        Onboard stylists, assign service specializations, configure working hours/breaks, and manage leave dates.
      </p>

      {error && (
        <div role="alert" className="mt-4 rounded-xl border border-roseAccent/40 bg-roseAccent/10 p-3 text-sm text-roseDark">
          {error}
        </div>
      )}
      {message && (
        <div role="status" className="mt-4 rounded-xl border border-emerald-700/30 bg-emerald-50 p-3 text-sm text-emerald-900">
          {message}
        </div>
      )}

      <div className="mt-8 grid gap-8 lg:grid-cols-12">
        <div className="lg:col-span-5">
          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Add Stylist</h2>
            <form onSubmit={handleCreateStaff} className="mt-4 space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <input
                  type="text"
                  placeholder="Full Name"
                  value={newStaff.fullName}
                  onChange={(e) => setNewStaff({ ...newStaff, fullName: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="text"
                  placeholder="Display Name"
                  value={newStaff.displayName}
                  onChange={(e) => setNewStaff({ ...newStaff, displayName: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <input
                  type="email"
                  placeholder="Work Email"
                  value={newStaff.email}
                  onChange={(e) => setNewStaff({ ...newStaff, email: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="tel"
                  placeholder="Phone"
                  value={newStaff.phone}
                  onChange={(e) => setNewStaff({ ...newStaff, phone: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-3 gap-3">
                <input
                  type="password"
                  placeholder="Initial Password"
                  value={newStaff.password}
                  onChange={(e) => setNewStaff({ ...newStaff, password: e.target.value })}
                  required
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="text"
                  placeholder="Title (e.g. Lead Stylist)"
                  value={newStaff.title}
                  onChange={(e) => setNewStaff({ ...newStaff, title: e.target.value })}
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
                <input
                  type="number"
                  min="0"
                  placeholder="Exp (yrs)"
                  value={newStaff.experienceYears}
                  onChange={(e) => setNewStaff({ ...newStaff, experienceYears: e.target.value })}
                  className="rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>

              <div>
                <p className="text-xs font-medium text-espresso">Service Specializations</p>
                <div className="mt-1.5 flex max-h-36 flex-wrap gap-1.5 overflow-y-auto rounded-xl border border-sand bg-cream/50 p-2.5">
                  {services.map((svc) => (
                    <label
                      key={svc.id}
                      className="inline-flex cursor-pointer items-center gap-1.5 rounded-full border border-sand bg-ivory px-2.5 py-1 text-xs"
                    >
                      <input
                        type="checkbox"
                        checked={newStaff.serviceIds.includes(svc.id)}
                        onChange={() => toggleService(svc.id)}
                      />
                      <span>{svc.name}</span>
                    </label>
                  ))}
                </div>
              </div>

              <Button type="submit" className="gap-1.5">
                <Plus className="h-4 w-4" />
                Add Stylist
              </Button>
            </form>
          </Card>
        </div>

        <div className="space-y-6 lg:col-span-7">
          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Stylists ({staffList.length})</h2>
            <div className="mt-4 divide-y divide-sand">
              {staffList.map((st) => (
                <div key={st.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                  <div>
                    <p className="font-medium text-charcoal">{st.displayName}</p>
                    <p className="text-xs text-taupe">
                      {st.title || 'Stylist'} · {st.experienceYears} yrs · {(st.services || []).length} services
                    </p>
                  </div>
                  <Button
                    variant="secondary"
                    className="gap-1.5 px-3.5 py-1.5 text-xs"
                    onClick={() => selectStaffForSchedule(st)}
                  >
                    <Calendar className="h-3.5 w-3.5" />
                    Schedule &amp; Leaves
                  </Button>
                </div>
              ))}
            </div>
          </Card>

          {selectedStaff && (
            <Card>
              <h2 className="text-xl font-semibold text-charcoal">
                Weekly Schedule — {selectedStaff.displayName}
              </h2>
              <div className="mt-4 space-y-2">
                <div className="grid grid-cols-12 gap-2 text-[11px] font-semibold uppercase tracking-wide text-taupe">
                  <span className="col-span-2">Day</span>
                  <span className="col-span-2">Status</span>
                  <span className="col-span-2">Start</span>
                  <span className="col-span-2">End</span>
                  <span className="col-span-2">Break Start</span>
                  <span className="col-span-2">Break End</span>
                </div>
                {schedule.map((day, idx) => (
                  <div key={day.dayOfWeek} className="grid grid-cols-12 items-center gap-2 text-xs">
                    <span className="col-span-2 font-medium text-charcoal">
                      {dayLabels[day.dayOfWeek - 1]}
                    </span>
                    <label className="col-span-2 flex items-center gap-1">
                      <input
                        type="checkbox"
                        checked={day.workingDay}
                        onChange={(e) => {
                          const next = [...schedule];
                          next[idx] = {
                            ...day,
                            workingDay: e.target.checked,
                            startTime: day.startTime || '09:00',
                            endTime: day.endTime || '20:00',
                          };
                          setSchedule(next);
                        }}
                      />
                      Open
                    </label>
                    {day.workingDay ? (
                      <>
                        <input
                          type="time"
                          aria-label={`${dayLabels[day.dayOfWeek - 1]} start time`}
                          value={(day.startTime || '').slice(0, 5)}
                          onChange={(e) => {
                            const next = [...schedule];
                            next[idx] = { ...day, startTime: e.target.value };
                            setSchedule(next);
                          }}
                          className="col-span-2 rounded-lg border border-sand bg-cream px-2 py-1"
                        />
                        <input
                          type="time"
                          aria-label={`${dayLabels[day.dayOfWeek - 1]} end time`}
                          value={(day.endTime || '').slice(0, 5)}
                          onChange={(e) => {
                            const next = [...schedule];
                            next[idx] = { ...day, endTime: e.target.value };
                            setSchedule(next);
                          }}
                          className="col-span-2 rounded-lg border border-sand bg-cream px-2 py-1"
                        />
                        <input
                          type="time"
                          aria-label={`${dayLabels[day.dayOfWeek - 1]} break start`}
                          value={(day.breakStart || '').slice(0, 5)}
                          onChange={(e) => {
                            const next = [...schedule];
                            next[idx] = { ...day, breakStart: e.target.value || null };
                            setSchedule(next);
                          }}
                          className="col-span-2 rounded-lg border border-sand bg-cream px-2 py-1"
                        />
                        <input
                          type="time"
                          aria-label={`${dayLabels[day.dayOfWeek - 1]} break end`}
                          value={(day.breakEnd || '').slice(0, 5)}
                          onChange={(e) => {
                            const next = [...schedule];
                            next[idx] = { ...day, breakEnd: e.target.value || null };
                            setSchedule(next);
                          }}
                          className="col-span-2 rounded-lg border border-sand bg-cream px-2 py-1"
                        />
                      </>
                    ) : (
                      <span className="col-span-8 text-taupe">Off duty</span>
                    )}
                  </div>
                ))}
              </div>
              <Button onClick={handleSaveSchedule} className="mt-4">
                Save Schedule
              </Button>

              <div className="mt-8 border-t border-sand pt-6">
                <h3 className="text-lg font-semibold text-charcoal">Scheduled Leaves</h3>
                <form onSubmit={handleAddLeave} className="mt-3 flex flex-wrap gap-2">
                  <input
                    type="date"
                    value={leaveDate}
                    onChange={(e) => setLeaveDate(e.target.value)}
                    required
                    className="rounded-xl border border-sand bg-cream px-3 py-1.5 text-sm"
                  />
                  <input
                    type="text"
                    placeholder="Reason (optional)"
                    value={leaveReason}
                    onChange={(e) => setLeaveReason(e.target.value)}
                    className="flex-1 rounded-xl border border-sand bg-cream px-3 py-1.5 text-sm"
                  />
                  <Button type="submit" variant="secondary">
                    Add Leave
                  </Button>
                </form>

                <ul className="mt-3 space-y-2 text-sm">
                  {leaves.map((lv) => (
                    <li key={lv.id} className="flex items-center justify-between rounded-xl border border-sand bg-cream/50 px-3 py-2">
                      <span>
                        {lv.leaveDate} {lv.reason ? `— ${lv.reason}` : ''}
                      </span>
                      <button
                        type="button"
                        onClick={() => handleDeleteLeave(lv.id)}
                        className="text-roseDark hover:opacity-75"
                        aria-label="Remove leave"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            </Card>
          )}
        </div>
      </div>
    </div>
    </AdminLayout>
  );
}
