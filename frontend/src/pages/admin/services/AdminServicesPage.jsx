import { useEffect, useState } from 'react';
import { Plus, Power } from 'lucide-react';
import AdminLayout from '../../../components/layout/AdminLayout';
import Button from '../../../components/common/Button';
import Card from '../../../components/common/Card';
import {
  adminCreateCategory,
  adminCreateService,
  adminDeactivateService,
  adminFetchCategories,
  adminFetchServices,
  adminUpdateService,
} from '../../../services/catalogService';

const emptyForm = {
  categoryId: '',
  name: '',
  description: '',
  price: '',
  durationMinutes: '45',
  bufferMinutes: '10',
  homeServiceAvailable: true,
  active: true,
};

export default function AdminServicesPage() {
  const [categories, setCategories] = useState([]);
  const [services, setServices] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [categoryName, setCategoryName] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadAll = async () => {
    try {
      const [catRes, svcRes] = await Promise.all([
        adminFetchCategories(),
        adminFetchServices(),
      ]);
      const cats = catRes?.data || [];
      setCategories(cats);
      setServices(svcRes?.data || []);
      if (!form.categoryId && cats.length > 0) {
        setForm((prev) => ({ ...prev, categoryId: String(cats[0].id) }));
      }
    } catch (err) {
      setError(err?.message || 'Failed to load catalog.');
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleSaveService = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    const payload = {
      categoryId: Number(form.categoryId),
      name: form.name,
      description: form.description,
      price: Number(form.price),
      durationMinutes: Number(form.durationMinutes),
      bufferMinutes: Number(form.bufferMinutes || 0),
      homeServiceAvailable: form.homeServiceAvailable,
      active: form.active,
    };
    try {
      if (editingId) {
        await adminUpdateService(editingId, payload);
        setMessage('Service updated.');
      } else {
        await adminCreateService(payload);
        setMessage('Service created.');
      }
      setEditingId(null);
      setForm({ ...emptyForm, categoryId: categories[0] ? String(categories[0].id) : '' });
      await loadAll();
    } catch (err) {
      setError(err?.message || 'Could not save service.');
    }
  };

  const handleCreateCategory = async (e) => {
    e.preventDefault();
    if (!categoryName.trim()) return;
    setError('');
    setMessage('');
    try {
      await adminCreateCategory({ name: categoryName.trim(), displayOrder: categories.length + 1, active: true });
      setCategoryName('');
      setMessage('Category added.');
      await loadAll();
    } catch (err) {
      setError(err?.message || 'Could not create category.');
    }
  };

  const handleActivate = async (svc) => {
    setError('');
    setMessage('');
    try {
      await adminUpdateService(svc.id, {
        categoryId: svc.categoryId,
        name: svc.name,
        description: svc.description || '',
        price: Number(svc.price),
        durationMinutes: Number(svc.durationMinutes),
        bufferMinutes: Number(svc.bufferMinutes || 0),
        homeServiceAvailable: svc.homeServiceAvailable,
        active: true,
      });
      setMessage(`Service "${svc.name}" activated.`);
      await loadAll();
    } catch (err) {
      setError(err?.message || 'Failed to activate service.');
    }
  };

  const handleDeactivate = async (id) => {
    setError('');
    setMessage('');
    try {
      await adminDeactivateService(id);
      setMessage('Service deactivated.');
      await loadAll();
    } catch (err) {
      setError(err?.message || 'Failed to deactivate service.');
    }
  };

  return (
    <AdminLayout>
      <div>
        <h1 className="text-3xl font-semibold text-charcoal">Services &amp; Categories Management</h1>
      <p className="mt-1 text-sm text-taupe">
        Manage service pricing, durations, buffers, and home-service availability.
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
        <div className="space-y-6 lg:col-span-5">
          <Card>
            <h2 className="text-xl font-semibold text-charcoal">
              {editingId ? 'Edit Service' : 'Add Service'}
            </h2>
            <form onSubmit={handleSaveService} className="mt-4 space-y-3">
              <div>
                <label className="block text-xs font-medium text-espresso">Category</label>
                <select
                  value={form.categoryId}
                  onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                  required
                >
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-espresso">Service Name</label>
                <input
                  type="text"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  required
                  className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-espresso">Description</label>
                <textarea
                  rows={2}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium text-espresso">Price (₹)</label>
                  <input
                    type="number"
                    min="1"
                    step="0.01"
                    value={form.price}
                    onChange={(e) => setForm({ ...form, price: e.target.value })}
                    required
                    className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-espresso">Duration (m)</label>
                  <input
                    type="number"
                    min="5"
                    value={form.durationMinutes}
                    onChange={(e) => setForm({ ...form, durationMinutes: e.target.value })}
                    required
                    className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-espresso">Buffer (m)</label>
                  <input
                    type="number"
                    min="0"
                    value={form.bufferMinutes}
                    onChange={(e) => setForm({ ...form, bufferMinutes: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="flex flex-wrap gap-4">
                <label className="flex items-center gap-2 text-xs text-espresso">
                  <input
                    type="checkbox"
                    checked={form.homeServiceAvailable}
                    onChange={(e) => setForm({ ...form, homeServiceAvailable: e.target.checked })}
                  />
                  Available for Home Service
                </label>
                <label className="flex items-center gap-2 text-xs text-espresso">
                  <input
                    type="checkbox"
                    checked={form.active}
                    onChange={(e) => setForm({ ...form, active: e.target.checked })}
                  />
                  Active (Visible &amp; Bookable)
                </label>
              </div>
              <div className="flex gap-2 pt-2">
                <Button type="submit" className="gap-1.5">
                  <Plus className="h-4 w-4" />
                  {editingId ? 'Save Changes' : 'Create Service'}
                </Button>
                {editingId && (
                  <Button
                    variant="secondary"
                    onClick={() => {
                      setEditingId(null);
                      setForm({ ...emptyForm, categoryId: categories[0] ? String(categories[0].id) : '' });
                    }}
                  >
                    Cancel
                  </Button>
                )}
              </div>
            </form>
          </Card>

          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Quick Add Category</h2>
            <form onSubmit={handleCreateCategory} className="mt-3 flex gap-2">
              <input
                type="text"
                value={categoryName}
                onChange={(e) => setCategoryName(e.target.value)}
                placeholder="Category name..."
                className="flex-1 rounded-xl border border-sand bg-cream px-3 py-2 text-sm"
              />
              <Button type="submit" variant="secondary">
                Add
              </Button>
            </form>
          </Card>
        </div>

        <div className="lg:col-span-7">
          <Card>
            <h2 className="text-xl font-semibold text-charcoal">Catalog Services ({services.length})</h2>
            <div className="mt-4 divide-y divide-sand">
              {services.map((svc) => (
                <div key={svc.id} className="flex flex-wrap items-center justify-between gap-4 py-3.5">
                  <div>
                    <p className="font-medium text-charcoal">
                      {svc.name}{' '}
                      {!svc.active && (
                        <span className="ml-2 rounded-full bg-sand px-2 py-0.5 text-[10px] text-taupe">
                          Inactive
                        </span>
                      )}
                    </p>
                    <p className="text-xs text-taupe">
                      {svc.categoryName} · ₹{Number(svc.price).toLocaleString('en-IN')} · {svc.durationMinutes}m (+{svc.bufferMinutes}m buffer)
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="secondary"
                      className="px-3 py-1.5 text-xs"
                      onClick={() => {
                        setEditingId(svc.id);
                        setForm({
                          categoryId: String(svc.categoryId),
                          name: svc.name,
                          description: svc.description || '',
                          price: String(svc.price),
                          durationMinutes: String(svc.durationMinutes),
                          bufferMinutes: String(svc.bufferMinutes),
                          homeServiceAvailable: svc.homeServiceAvailable,
                          active: svc.active,
                        });
                      }}
                    >
                      Edit
                    </Button>
                    {svc.active ? (
                      <Button
                        variant="ghost"
                        className="px-3 py-1.5 text-xs text-roseDark"
                        onClick={() => handleDeactivate(svc.id)}
                      >
                        <Power className="mr-1 h-3.5 w-3.5" />
                        Deactivate
                      </Button>
                    ) : (
                      <Button
                        variant="secondary"
                        className="px-3 py-1.5 text-xs text-emerald-800"
                        onClick={() => handleActivate(svc)}
                      >
                        <Power className="mr-1 h-3.5 w-3.5" />
                        Activate
                      </Button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    </div>
    </AdminLayout>
  );
}
