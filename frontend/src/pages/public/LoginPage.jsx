import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { useAuth } from '../../context/AuthContext';
import { loginSchema } from '../../validation/authSchemas';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [serverError, setServerError] = useState('');
  const [needsVerificationEmail, setNeedsVerificationEmail] = useState('');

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
    setNeedsVerificationEmail('');
    try {
      const user = await login(values);
      const from = location.state?.from;
      if (from) {
        navigate(from, { replace: true });
      } else if (user.roles?.includes('ADMIN')) {
        navigate('/admin', { replace: true });
      } else if (user.roles?.includes('STAFF')) {
        navigate('/staff', { replace: true });
      } else {
        navigate('/dashboard', { replace: true });
      }
    } catch (err) {
      if (err?.data?.errorCode === 'EMAIL_NOT_VERIFIED') {
        setNeedsVerificationEmail(values.email);
      }
      setServerError(err?.message || 'Sign in failed. Check your credentials.');
    }
  };

  return (
    <div className="mx-auto max-w-md px-4 py-14 sm:px-6">
      <Card className="p-8">
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          Welcome Back
        </p>
        <h1 className="mt-2 text-3xl font-semibold text-charcoal">Sign in to SalonEase</h1>
        <p className="mt-2 text-sm text-taupe">
          Access your upcoming appointments, booking status, and payment receipts.
        </p>

        {serverError && (
          <div role="alert" className="mt-5 rounded-xl border border-roseAccent/40 bg-roseAccent/10 px-4 py-3 text-sm text-roseDark">
            <p>{serverError}</p>
            {needsVerificationEmail && (
              <Link
                to={`/verify-email?email=${encodeURIComponent(needsVerificationEmail)}`}
                className="mt-2 inline-block font-semibold underline"
              >
                Verify your email now →
              </Link>
            )}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
          <div>
            <label htmlFor="loginEmail" className="block text-sm font-medium text-espresso">
              Email Address
            </label>
            <input
              id="loginEmail"
              type="email"
              {...register('email')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="asha@example.com"
            />
            {errors.email && (
              <p className="mt-1 text-xs text-roseDark">{errors.email.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="loginPassword" className="block text-sm font-medium text-espresso">
              Password
            </label>
            <input
              id="loginPassword"
              type="password"
              {...register('password')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="Your password"
            />
            {errors.password && (
              <p className="mt-1 text-xs text-roseDark">{errors.password.message}</p>
            )}
          </div>

          <Button type="submit" disabled={isSubmitting} className="w-full py-3">
            {isSubmitting ? 'Signing in...' : 'Sign In'}
          </Button>
        </form>

        <p className="mt-6 text-center text-sm text-taupe">
          New to SalonEase?{' '}
          <Link to="/register" className="font-medium text-charcoal underline decoration-goldAccent">
            Create an account
          </Link>
        </p>
      </Card>
    </div>
  );
}
