import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import Card from '../common/Card';

export default function ProtectedRoute({ allowedRoles = [], loginPath = '/login', children }) {
  const { isAuthenticated, loading, user } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-16 text-center text-sm text-taupe">
        Verifying your session...
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to={loginPath} replace state={{ from: location.pathname }} />;
  }

  if (allowedRoles.length > 0) {
    const userRoles = user?.roles || [];
    const authorized = allowedRoles.some((role) => userRoles.includes(role));
    if (!authorized) {
      return (
        <div className="mx-auto max-w-2xl px-4 py-16">
          <Card>
            <h1 className="text-2xl font-semibold text-charcoal">Access Restricted</h1>
            <p className="mt-2 text-sm text-taupe">
              You do not have permission to view this area.
            </p>
          </Card>
        </div>
      );
    }
  }

  return children;
}
