import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../context/AuthContext';
import { WarehousesPage } from './WarehousesPage';
import { authApi } from '../api/authApi';
import { warehouseApi } from '../api/warehouseApi';

vi.mock('../api/authApi', () => ({
  authApi: { login: vi.fn(), refresh: vi.fn(), logout: vi.fn(), getCurrentUser: vi.fn() },
}));

vi.mock('../api/warehouseApi', () => ({
  warehouseApi: { list: vi.fn() },
}));

describe('WarehousesPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: {
        id: 'u-1', email: 'admin@stockflow.local', firstName: 'Admin', lastName: 'User',
        status: 'ACTIVE', roles: ['ROLE_ADMIN'], permissions: ['WAREHOUSES_VIEW', 'WAREHOUSES_CREATE'],
        createdAt: '2026-12-28T00:00:00Z',
      },
    });
    vi.mocked(warehouseApi.list).mockResolvedValue({
      content: [
        {
          id: 'w-1', warehouseCode: 'WH01', name: 'Central DC', description: null,
          warehouseType: 'DISTRIBUTION', status: 'ACTIVE', addressLine1: '1 Logistics Blvd',
          addressLine2: null, city: 'Chicago', state: 'IL', postalCode: '60601', countryCode: 'US',
          timezone: 'America/Chicago', contactName: null, contactEmail: null, contactPhone: null,
          totalCapacity: 5000, capacityUnit: 'PALLETS', version: 0,
          createdAt: '2026-12-28T00:00:00Z', updatedAt: '2026-12-28T00:00:00Z',
          createdBy: 'u-1', updatedBy: 'u-1',
        },
      ],
      page: 0, size: 10, totalElements: 1, totalPages: 1, first: true, last: true,
    });
  });

  it('renders warehouses with configured capacity', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <AuthProvider>
            <WarehousesPage />
          </AuthProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('Central DC')).toBeInTheDocument();
    expect(screen.getByText('WH01')).toBeInTheDocument();
    expect(screen.getByText(/5000 PALLETS/i)).toBeInTheDocument();
  });
});
