import { useEffect, useState } from 'react';
import AdminLayout from '../../components/layout/AdminLayout';
import Card from '../../components/common/Card';
import StatusBadge from '../../components/common/StatusBadge';
import { fetchAdminNotifications } from '../../services/adminService';

export default function AdminNotificationsPage() {
  const [logs, setLogs] = useState([]);

  useEffect(() => {
    fetchAdminNotifications().then((res) => setLogs(res?.data || [])).catch(() => {});
  }, []);

  return (
    <AdminLayout>
      <h1 className="text-3xl font-semibold text-charcoal">Email Notification Logs</h1>
      <p className="mt-1 text-sm text-taupe">Audit trail of queued, sent, and retried transactional notifications.</p>
      <div className="mt-6 space-y-3">
        {logs.length === 0 ? (
          <Card><p className="text-sm text-taupe">No notifications logged yet.</p></Card>
        ) : (
          logs.map((n) => (
            <Card key={n.id} className="flex flex-wrap items-center justify-between gap-3 text-sm">
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-semibold text-charcoal">{n.templateName}</span>
                  <StatusBadge status={n.status} />
                </div>
                <p className="mt-1 text-xs text-taupe">
                  To: {n.recipientEmail} · {n.subject}
                </p>
              </div>
              <span className="text-xs text-taupe">
                Attempts: {n.attemptCount} · {new Date(n.createdAt).toLocaleString()}
              </span>
            </Card>
          ))
        )}
      </div>
    </AdminLayout>
  );
}
