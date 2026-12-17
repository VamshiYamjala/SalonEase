import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { AuthProvider } from '../../context/AuthContext';
import BookAppointmentPage from './BookAppointmentPage';
import AdvancePaymentPage from './AdvancePaymentPage';
import AdminPaymentsPage from '../admin/payments/AdminPaymentsPage';
import * as catalogService from '../../services/catalogService';
import * as bookingService from '../../services/bookingService';
import * as paymentService from '../../services/paymentService';
import * as adminService from '../../services/adminService';

vi.mock('../../services/authService', () => ({
  refreshAccessToken: vi.fn().mockRejectedValue(new Error('No session')),
  logoutUser: vi.fn(),
  loginUser: vi.fn(),
}));

vi.mock('../../services/catalogService', () => ({
  fetchServices: vi.fn(),
  fetchStaff: vi.fn(),
}));

vi.mock('../../services/bookingService', () => ({
  fetchServiceAreas: vi.fn(),
  fetchAvailability: vi.fn(),
  createBookingHold: vi.fn(),
  fetchBookingById: vi.fn(),
}));

vi.mock('../../services/paymentService', () => ({
  generateAdvanceQr: vi.fn(),
  submitUtrPayment: vi.fn(),
}));

vi.mock('../../services/adminService', () => ({
  fetchPendingPayments: vi.fn(),
  fetchPaymentHistory: vi.fn(),
  fetchPaymentDetail: vi.fn(),
  fetchPaymentEvidenceBlob: vi.fn(),
  approvePayment: vi.fn(),
  rejectPayment: vi.fn(),
}));

describe('Booking, UPI QR Payment & Admin Verification UI', () => {
  beforeEach(() => {
    vi.clearAllMocks();

    catalogService.fetchServices.mockResolvedValue({
      success: true,
      data: [
        { id: 1, name: 'Signature Haircut', price: 450, durationMinutes: 45, homeServiceAvailable: true },
        { id: 2, name: 'Hair Spa', price: 750, durationMinutes: 60, homeServiceAvailable: true },
      ],
    });
    catalogService.fetchStaff.mockResolvedValue({
      success: true,
      data: [{ id: 10, displayName: 'Meera K.', title: 'Lead Stylist' }],
    });
    bookingService.fetchServiceAreas.mockResolvedValue({
      success: true,
      data: [{ id: 1, areaName: 'Indiranagar', city: 'Bengaluru', postalCode: '560038', baseCharge: 150, minBookingAmount: 600 }],
    });
    bookingService.fetchAvailability.mockResolvedValue({
      success: true,
      data: {
        totalServiceDurationMinutes: 105,
        subtotal: 1200,
        homeServiceFee: 0,
        totalAmount: 1200,
        advanceRequired: 240,
        balanceDue: 960,
        slots: [
          {
            startTime: '10:00',
            endTime: '11:45',
            appointmentStartUtc: '2026-12-20T04:30:00Z',
            appointmentEndUtc: '2026-12-20T06:15:00Z',
          },
        ],
      },
    });
    bookingService.createBookingHold.mockResolvedValue({
      success: true,
      data: { id: 99, bookingReference: 'SE-20261220-000099' },
    });
  });

  it('allows multi-service selection, slot selection, and creates booking hold', async () => {
    render(
      <MemoryRouter initialEntries={['/book']}>
        <AuthProvider>
          <Routes>
            <Route path="/book" element={<BookAppointmentPage />} />
            <Route path="/bookings/:bookingId/pay" element={<div>Payment Screen Loaded</div>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    const svc1 = await screen.findByText('Signature Haircut');
    const svc2 = screen.getByText('Hair Spa');
    fireEvent.click(svc1);
    fireEvent.click(svc2);

    const slotBtn = await screen.findByRole('button', { name: '10:00' });
    fireEvent.click(slotBtn);

    expect(screen.getByText('₹240')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Reserve Slot & Pay 20% Advance/i }));
    expect(await screen.findByText('Payment Screen Loaded')).toBeInTheDocument();
    expect(bookingService.createBookingHold).toHaveBeenCalledWith(
      expect.objectContaining({
        serviceIds: [1, 2],
        bookingType: 'SALON',
        appointmentStart: '2026-12-20T04:30:00Z',
      })
    );
  });

  it('displays QR code, countdown, and submits UTR on AdvancePaymentPage', async () => {
    const futureExpiry = new Date(Date.now() + 240_000).toISOString();
    bookingService.fetchBookingById
      .mockResolvedValueOnce({
        success: true,
        data: { id: 99, bookingReference: 'SE-20261220-000099', status: 'PAYMENT_REQUIRED', holdExpiresAt: futureExpiry },
      })
      .mockResolvedValueOnce({
        success: true,
        data: { id: 99, bookingReference: 'SE-20261220-000099', status: 'PAYMENT_SUBMITTED', holdExpiresAt: futureExpiry },
      });

    paymentService.generateAdvanceQr.mockResolvedValue({
      success: true,
      data: {
        id: 501,
        attemptReference: 'SE-20261220-000099-P1',
        merchantUpiId: 'salonease@upi',
        expectedAmount: 240,
        qrCodeDataUrl: 'data:image/png;base64,AAAA',
        expiresAt: futureExpiry,
        status: 'CREATED',
      },
    });
    paymentService.submitUtrPayment.mockResolvedValue({
      success: true,
      data: { id: 501, status: 'UNDER_REVIEW', bookingStatus: 'PAYMENT_SUBMITTED' },
    });

    render(
      <MemoryRouter initialEntries={['/bookings/99/pay']}>
        <AuthProvider>
          <Routes>
            <Route path="/bookings/:bookingId/pay" element={<AdvancePaymentPage />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(await screen.findByAltText('SalonEase UPI Payment QR Code')).toBeInTheDocument();
    expect(screen.getByText('salonease@upi')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/UPI Transaction Reference \/ UTR/i), {
      target: { value: 'UTR123456789012' },
    });
    fireEvent.click(screen.getByRole('button', { name: /Submit Payment Reference/i }));

    expect(await screen.findByText(/Payment Under Manual Verification/i)).toBeInTheDocument();
    expect(paymentService.submitUtrPayment).toHaveBeenCalledTimes(1);
  });

  it('renders admin pending verification queue and handles approval modal', async () => {
    const item = {
      paymentAttemptId: 501,
      bookingReference: 'SE-20261220-000099',
      attemptStatus: 'UNDER_REVIEW',
      customerName: 'Asha Rao',
      customerEmail: 'asha@example.com',
      customerPhone: '+919876543210',
      stylistName: 'Meera K.',
      serviceNames: ['Signature Haircut'],
      appointmentStart: '2026-12-20T04:30:00Z',
      expectedAmount: 240,
      transactionReference: 'UTR123456789012',
      hasEvidence: false,
      overdueReview: false,
    };

    adminService.fetchPendingPayments.mockResolvedValue({ success: true, data: [item] });
    adminService.fetchPaymentHistory.mockResolvedValue({ success: true, data: [] });
    adminService.fetchPaymentDetail.mockResolvedValue({ success: true, data: item });
    adminService.approvePayment.mockResolvedValue({
      success: true,
      data: { ...item, attemptStatus: 'APPROVED' },
    });

    render(
      <MemoryRouter initialEntries={['/admin/payments']}>
        <AuthProvider>
          <AdminPaymentsPage />
        </AuthProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText('UTR123456789012')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Inspect/i }));

    const approveBtn = await screen.findByRole('button', { name: /Approve Payment/i });
    fireEvent.click(approveBtn);

    fireEvent.click(await screen.findByRole('button', { name: /Confirm Approval/i }));

    await waitFor(() => {
      expect(adminService.approvePayment).toHaveBeenCalledWith(501, {
        actualCreditedAmount: 240,
        verificationNotes: '',
      });
    });
  });
});
