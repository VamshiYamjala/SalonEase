import Card from '../../components/common/Card';
import { useAuth } from '../../context/AuthContext';

export default function ProfilePage() {
  const { user } = useAuth();

  return (
    <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6 lg:px-8">
      <Card>
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">Guest Profile</p>
        <h1 className="mt-1 text-3xl font-semibold text-charcoal">{user?.fullName}</h1>
        <dl className="mt-6 space-y-3 border-t border-sand pt-5 text-sm">
          <div className="flex justify-between">
            <dt className="text-taupe">Email Address</dt>
            <dd className="font-medium text-charcoal">{user?.email}</dd>
          </div>
          <div className="flex justify-between">
            <dt className="text-taupe">Phone</dt>
            <dd className="font-medium text-charcoal">{user?.phone}</dd>
          </div>
          <div className="flex justify-between">
            <dt className="text-taupe">Email Verification</dt>
            <dd className="font-medium text-emerald-800">
              {user?.emailVerified ? 'Verified' : 'Pending'}
            </dd>
          </div>
          <div className="flex justify-between">
            <dt className="text-taupe">Roles</dt>
            <dd className="font-medium text-charcoal">{(user?.roles || []).join(', ')}</dd>
          </div>
        </dl>
      </Card>
    </div>
  );
}
