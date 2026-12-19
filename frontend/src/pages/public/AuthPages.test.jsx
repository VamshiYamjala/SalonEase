import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { AuthProvider } from '../../context/AuthContext';
import AppRoutes from '../../routes/AppRoutes';
import * as authService from '../../services/authService';

vi.mock('../../services/healthService', () => ({
  fetchBackendHealth: vi.fn().mockResolvedValue({
    success: true,
    data: { status: 'UP', database: 'CONNECTED' },
  }),
}));

vi.mock('../../services/authService', () => ({
  registerCustomer: vi.fn(),
  verifyEmailOtp: vi.fn(),
  resendVerificationOtp: vi.fn(),
  loginUser: vi.fn(),
  refreshAccessToken: vi.fn().mockRejectedValue(new Error('No session')),
  logoutUser: vi.fn(),
  fetchCurrentUser: vi.fn(),
}));

function renderWithRoute(initialRoute) {
  return render(
    <MemoryRouter initialEntries={[initialRoute]}>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('Phase 3 Frontend Authentication Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    authService.refreshAccessToken.mockRejectedValue(new Error('No session'));
  });

  it('validates password mismatch on RegisterPage and submits valid registration', async () => {
    authService.registerCustomer.mockResolvedValue({ success: true, data: { email: 'asha@example.com' } });
    renderWithRoute('/register');

    fireEvent.change(screen.getByLabelText(/Full Name/i), { target: { value: 'Asha Rao' } });
    fireEvent.change(screen.getByLabelText(/Email Address/i), { target: { value: 'asha@example.com' } });
    fireEvent.change(screen.getByLabelText(/Phone Number/i), { target: { value: '+91 9876543210' } });
    fireEvent.change(screen.getByLabelText(/^Password$/i), { target: { value: 'StrongPass1!' } });
    fireEvent.change(screen.getByLabelText(/Confirm Password/i), { target: { value: 'WrongPass!' } });
    fireEvent.click(screen.getByRole('button', { name: /Create Account/i }));

    expect(await screen.findByText(/Passwords do not match/i)).toBeInTheDocument();
    expect(authService.registerCustomer).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText(/Confirm Password/i), { target: { value: 'StrongPass1!' } });
    fireEvent.click(screen.getByRole('button', { name: /Create Account/i }));

    await waitFor(() => {
      expect(authService.registerCustomer).toHaveBeenCalledTimes(1);
    });
  });

  it('submits email OTP verification on VerifyEmailPage', async () => {
    authService.verifyEmailOtp.mockResolvedValue({ success: true, data: { emailVerified: true } });
    renderWithRoute('/verify-email?email=asha@example.com');

    fireEvent.change(screen.getByLabelText(/6-Digit Code/i), { target: { value: '654321' } });
    fireEvent.click(screen.getByRole('button', { name: /Verify Email/i }));

    expect(await screen.findByText(/Email verified!/i)).toBeInTheDocument();
    expect(authService.verifyEmailOtp).toHaveBeenCalledWith({
      email: 'asha@example.com',
      otp: '654321',
    });
  });

  it('logs in customer and redirects to customer dashboard', async () => {
    authService.loginUser.mockResolvedValue({
      success: true,
      data: {
        accessToken: 'mock-jwt-token',
        user: {
          id: 1,
          fullName: 'Asha Rao',
          email: 'asha@example.com',
          roles: ['CUSTOMER'],
        },
      },
    });

    renderWithRoute('/login');

    fireEvent.change(screen.getByLabelText(/Email Address/i), { target: { value: 'asha@example.com' } });
    fireEvent.change(screen.getByLabelText(/Password/i), { target: { value: 'StrongPass1!' } });
    fireEvent.click(screen.getByRole('button', { name: /^Sign In$/i }));

    expect(await screen.findByText(/Welcome, Asha Rao/i)).toBeInTheDocument();
  });

  it('blocks unauthenticated access to protected /admin route', async () => {
    renderWithRoute('/admin');
    expect(await screen.findByText(/Admin & Staff Portal/i)).toBeInTheDocument();
  });

  it('shows SMTP delivery warning after registration and resend API errors on VerifyEmailPage', async () => {
    const warning =
      'Account created, but the verification email could not be sent because SMTP is not configured on the server.';
    authService.registerCustomer.mockResolvedValue({
      success: true,
      message: warning,
      data: { email: 'asha@example.com' },
    });
    authService.resendVerificationOtp.mockRejectedValue({
      status: 503,
      message: 'Email delivery is not configured on the server.',
    });

    renderWithRoute('/register');

    fireEvent.change(screen.getByLabelText(/Full Name/i), { target: { value: 'Asha Rao' } });
    fireEvent.change(screen.getByLabelText(/Email Address/i), { target: { value: 'asha@example.com' } });
    fireEvent.change(screen.getByLabelText(/Phone Number/i), { target: { value: '+91 9876543210' } });
    fireEvent.change(screen.getByLabelText(/^Password$/i), { target: { value: 'StrongPass1!' } });
    fireEvent.change(screen.getByLabelText(/Confirm Password/i), { target: { value: 'StrongPass1!' } });
    fireEvent.click(screen.getByRole('button', { name: /Create Account/i }));

    expect(await screen.findByText(warning)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Resend OTP/i }));
    expect(await screen.findByText(/Email delivery is not configured on the server/i)).toBeInTheDocument();
  });
});
