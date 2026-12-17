import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import App from './App';

vi.mock('./services/healthService', () => ({
  fetchBackendHealth: vi.fn().mockResolvedValue({
    success: true,
    data: { status: 'UP', database: 'CONNECTED' },
  }),
}));

describe('SalonEase App Shell', () => {
  it('renders brand title and primary navigation actions', async () => {
    render(<App />);
    expect(screen.getAllByText('SalonEase').length).toBeGreaterThan(0);
    expect(
      screen.getByText(/Effortless salon rituals, tailored to your schedule/i)
    ).toBeInTheDocument();
    expect(
      await screen.findByText(/Backend UP · Database CONNECTED/i)
    ).toBeInTheDocument();
  });
});
