import { useEffect, useState } from 'react';
import AdminLayout from '../../components/layout/AdminLayout';
import Card from '../../components/common/Card';
import { fetchAdminCustomers } from '../../services/adminService';

export default function AdminCustomersPage() {
  const [customers, setCustomers] = useState([]);

  useEffect(() => {
    fetchAdminCustomers().then((res) => setCustomers(res?.data || [])).catch(() => {});
  }, []);

  return (
    <AdminLayout>
      <h1 className="text-3xl font-semibold text-charcoal">Registered Customers ({customers.length})</h1>
      <Card className="mt-6 overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-sand text-xs uppercase text-taupe">
            <tr>
              <th className="py-2 pr-4">Name</th>
              <th className="py-2 pr-4">Email</th>
              <th className="py-2 pr-4">Phone</th>
              <th className="py-2">Verified</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-sand">
            {customers.map((c) => (
              <tr key={c.id}>
                <td className="py-2.5 pr-4 font-medium text-charcoal">{c.fullName}</td>
                <td className="py-2.5 pr-4 text-espresso">{c.email}</td>
                <td className="py-2.5 pr-4 text-taupe">{c.phone}</td>
                <td className="py-2.5 text-xs">{c.emailVerified ? 'Yes' : 'Pending'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Card>
    </AdminLayout>
  );
}
