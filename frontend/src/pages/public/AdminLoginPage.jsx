import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Shield } from 'lucide-react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { useAuth } from '../../context/AuthContext';
import { loginSchema } from '../../validation/authSchemas';

export default function AdminLoginPage() {
  const { login, logout } = useAuth();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const user = await login(values);
      if (user.roles?.includes('ADMIN')) {
        navigate('/admin', { replace: true });
      } else if (user.roles?.includes('STAFF')) {
        navigate('/staff', { replace: true });
      } else {
        await logout();
        setServerError('This portal is restricted to salon staff and administrators.');
      }
    } catch (err) {
      setServerError(err?.message || 'Portal sign in failed.');
    }
  };

  return (
    <div className="mx-auto max-w-md px-4 py-14 sm:px-6">
      <Card className="p-8">
        <div className="inline-flex items-center gap-2 rounded-full bg-sand px-3 py-1 text-xs font-semibold uppercase tracking-widest text-espresso">
          <Shield className="h-3.5 w-3.5" />
          Salon Operations
        </div>
        <h1 className="mt-3 text-3xl font-semibold text-charcoal">Admin &amp; Staff Portal</h1>
        <p className="mt-2 text-sm text-taupe">
          Sign in with your administrator or stylist credentials.
        </p>

        {serverError && (
          <div role="alert" className="mt-5 rounded-xl border border-roseAccent/40 bg-roseAccent/10 px-4 py-3 text-sm text-roseDark">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
          <div>
            <label htmlFor="portalEmail" className="block text-sm font-medium text-espresso">
              Work Email
            </label>
            <input
              id="portalEmail"
              type="email"
              {...register('email')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
            />
            {errors.email && (
              <p className="mt-1 text-xs text-roseDark">{errors.email.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="portalPassword" className="block text-sm font-medium text-espresso">
              Password
            </label>
            <input
              id="portalPassword"
              type="password"
              {...register('password')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
            />
            {errors.password && (
              <p className="mt-1 text-xs text-roseDark">{errors.password.message}</p>
            )}
          </div>

          <Button type="submit" disabled={isSubmitting} className="w-full py-3">
            {isSubmitting ? 'Signing in...' : 'Enter Operations Portal'}
          </Button>
        </form>
      </Card>
    </div>
  );
}
