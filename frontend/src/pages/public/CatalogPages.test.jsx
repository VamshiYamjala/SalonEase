import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { AuthProvider } from '../../context/AuthContext';
import AppRoutes from '../../routes/AppRoutes';
import * as catalogService from '../../services/catalogService';

vi.mock('../../services/authService', () => ({
  refreshAccessToken: vi.fn().mockRejectedValue(new Error('No session')),
  logoutUser: vi.fn(),
  loginUser: vi.fn(),
}));

vi.mock('../../services/catalogService', () => ({
  fetchCategories: vi.fn(),
  fetchServices: vi.fn(),
  fetchServiceById: vi.fn(),
  fetchStaff: vi.fn(),
  fetchStaffById: vi.fn(),
}));

describe('Phase 4 Public Catalog & Stylists UI', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    catalogService.fetchCategories.mockResolvedValue({
      success: true,
      data: [
        { id: 1, name: 'Hair Care & Styling', slug: 'hair-care' },
        { id: 2, name: 'Skin & Facial Rituals', slug: 'skin-facial' },
      ],
    });
    catalogService.fetchServices.mockResolvedValue({
      success: true,
      data: [
        {
          id: 1,
          categoryId: 1,
          categoryName: 'Hair Care & Styling',
          name: 'Signature Haircut & Finish',
          description: 'Precision cut and blow-dry.',
          price: 450,
          durationMinutes: 45,
          bufferMinutes: 10,
          homeServiceAvailable: true,
        },
        {
          id: 4,
          categoryId: 2,
          categoryName: 'Skin & Facial Rituals',
          name: 'Radiance Botanical Facial',
          description: 'Deep botanical facial.',
          price: 1400,
          durationMinutes: 60,
          bufferMinutes: 10,
          homeServiceAvailable: true,
        },
      ],
    });
    catalogService.fetchStaff.mockResolvedValue({
      success: true,
      data: [
        {
          id: 10,
          displayName: 'Meera K.',
          title: 'Lead Stylist',
          bio: 'Expert in hair and skin rituals.',
          experienceYears: 7,
          homeServiceEnabled: true,
          services: [{ id: 1, name: 'Signature Haircut & Finish', durationMinutes: 45 }],
        },
      ],
    });
  });

  it('renders services catalog and triggers category filter', async () => {
    render(
      <MemoryRouter initialEntries={['/services']}>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText('Signature Haircut & Finish')).toBeInTheDocument();
    expect(screen.getByText('Radiance Botanical Facial')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Skin & Facial Rituals' }));
    expect(catalogService.fetchServices).toHaveBeenLastCalledWith({ categoryId: '2' });
  });

  it('renders stylists showcase with specializations', async () => {
    render(
      <MemoryRouter initialEntries={['/stylists']}>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText('Meera K.')).toBeInTheDocument();
    expect(screen.getByText('Signature Haircut & Finish')).toBeInTheDocument();
  });
});
