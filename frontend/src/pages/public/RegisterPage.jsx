import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { registerCustomer } from '../../services/authService';
import { registerSchema } from '../../validation/authSchemas';

export default function RegisterPage() {
  const navigate = useNavigate();
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      fullName: '',
      email: '',
      phone: '',
      password: '',
      confirmPassword: '',
    },
  });

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const res = await registerCustomer(values);
      const message = res?.message || '';
      const hasDeliveryWarning =
        message.toLowerCase().includes('could not be sent') ||
        message.toLowerCase().includes('failed');
      navigate(`/verify-email?email=${encodeURIComponent(values.email)}`, {
        state: hasDeliveryWarning ? { deliveryWarning: message } : undefined,
      });
    } catch (err) {
      setServerError(err?.message || 'Registration failed. Please try again.');
    }
  };

  return (
    <div className="mx-auto max-w-lg px-4 py-14 sm:px-6">
      <Card className="p-8">
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          New Guest Account
        </p>
        <h1 className="mt-2 text-3xl font-semibold text-charcoal">Create your account</h1>
        <p className="mt-2 text-sm text-taupe">
          Register with your email to verify your account and manage salon bookings.
        </p>

        {serverError && (
          <div role="alert" className="mt-5 rounded-xl border border-roseAccent/40 bg-roseAccent/10 px-4 py-3 text-sm text-roseDark">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
          <div>
            <label htmlFor="fullName" className="block text-sm font-medium text-espresso">
              Full Name
            </label>
            <input
              id="fullName"
              type="text"
              {...register('fullName')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="Asha Rao"
            />
            {errors.fullName && (
              <p className="mt-1 text-xs text-roseDark">{errors.fullName.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="email" className="block text-sm font-medium text-espresso">
              Email Address
            </label>
            <input
              id="email"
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
            <label htmlFor="phone" className="block text-sm font-medium text-espresso">
              Phone Number
            </label>
            <input
              id="phone"
              type="tel"
              {...register('phone')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="+91 9876543210"
            />
            {errors.phone && (
              <p className="mt-1 text-xs text-roseDark">{errors.phone.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-espresso">
              Password
            </label>
            <input
              id="password"
              type="password"
              {...register('password')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="Minimum 8 characters"
            />
            {errors.password && (
              <p className="mt-1 text-xs text-roseDark">{errors.password.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="confirmPassword" className="block text-sm font-medium text-espresso">
              Confirm Password
            </label>
            <input
              id="confirmPassword"
              type="password"
              {...register('confirmPassword')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-sm text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="Re-enter password"
            />
            {errors.confirmPassword && (
              <p className="mt-1 text-xs text-roseDark">{errors.confirmPassword.message}</p>
            )}
          </div>

          <Button type="submit" disabled={isSubmitting} className="w-full py-3">
            {isSubmitting ? 'Creating account...' : 'Create Account'}
          </Button>
        </form>

        <p className="mt-6 text-center text-sm text-taupe">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-charcoal underline decoration-goldAccent">
            Sign in
          </Link>
        </p>
      </Card>
    </div>
  );
}
