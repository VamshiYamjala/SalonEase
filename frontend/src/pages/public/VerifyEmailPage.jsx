import { useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { resendVerificationOtp, verifyEmailOtp } from '../../services/authService';
import { verifyEmailSchema } from '../../validation/authSchemas';

export default function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();
  const initialEmail = searchParams.get('email') || '';

  const [serverError, setServerError] = useState(location.state?.deliveryWarning || '');
  const [statusMessage, setStatusMessage] = useState('');
  const [resending, setResending] = useState(false);

  const {
    register,
    handleSubmit,
    getValues,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(verifyEmailSchema),
    defaultValues: {
      email: initialEmail,
      otp: '',
    },
  });

  const onSubmit = async (values) => {
    setServerError('');
    setStatusMessage('');
    try {
      await verifyEmailOtp(values);
      setStatusMessage('Email verified! Redirecting to sign in...');
      setTimeout(() => navigate('/login'), 1000);
    } catch (err) {
      setServerError(err?.message || 'Verification failed. Check your OTP and try again.');
    }
  };

  const handleResend = async () => {
    const email = getValues('email');
    if (!email) {
      setServerError('Enter your email address first to resend the verification code.');
      return;
    }
    setServerError('');
    setStatusMessage('');
    setResending(true);
    try {
      const res = await resendVerificationOtp({ email });
      setStatusMessage(res?.message || 'Verification code resent.');
    } catch (err) {
      setServerError(err?.message || 'Could not resend OTP right now.');
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="mx-auto max-w-md px-4 py-14 sm:px-6">
      <Card className="p-8">
        <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">
          Email Verification
        </p>
        <h1 className="mt-2 text-3xl font-semibold text-charcoal">Verify your email</h1>
        <p className="mt-2 text-sm text-taupe">
          Enter the 6-digit verification code sent to your email address.
        </p>

        {serverError && (
          <div role="alert" className="mt-5 rounded-xl border border-roseAccent/40 bg-roseAccent/10 px-4 py-3 text-sm text-roseDark">
            {serverError}
          </div>
        )}
        {statusMessage && (
          <div role="status" className="mt-5 rounded-xl border border-emerald-700/30 bg-emerald-50 px-4 py-3 text-sm text-emerald-900">
            {statusMessage}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
          <div>
            <label htmlFor="verifyEmail" className="block text-sm font-medium text-espresso">
              Email Address
            </label>
            <input
              id="verifyEmail"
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
            <label htmlFor="otp" className="block text-sm font-medium text-espresso">
              6-Digit Code
            </label>
            <input
              id="otp"
              type="text"
              inputMode="numeric"
              maxLength={6}
              {...register('otp')}
              className="mt-1.5 w-full rounded-xl border border-sand bg-cream/60 px-4 py-2.5 text-center text-lg tracking-[0.4em] text-charcoal focus:border-goldAccent focus:outline-none"
              placeholder="123456"
            />
            {errors.otp && (
              <p className="mt-1 text-xs text-roseDark">{errors.otp.message}</p>
            )}
          </div>

          <Button type="submit" disabled={isSubmitting} className="w-full py-3">
            {isSubmitting ? 'Verifying...' : 'Verify Email'}
          </Button>
        </form>

        <div className="mt-5 flex items-center justify-between text-xs text-taupe">
          <button
            type="button"
            onClick={handleResend}
            disabled={resending}
            className="font-medium text-charcoal underline decoration-goldAccent disabled:opacity-50"
          >
            {resending ? 'Sending...' : 'Resend OTP'}
          </button>
          <Link to="/login" className="hover:text-charcoal">
            Back to Sign In
          </Link>
        </div>
      </Card>
    </div>
  );
}
