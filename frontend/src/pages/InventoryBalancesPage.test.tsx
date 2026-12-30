import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../context/AuthContext';
import { InventoryBalancesPage } from './InventoryBalancesPage';
import { authApi } from '../api/authApi';
import { inventoryApi } from '../api/inventoryApi';

vi.mock('../api/authApi', () => ({
  authApi: { login: vi.fn(), refresh: vi.fn(), logout: vi.fn(), getCurrentUser: vi.fn() },
}));

vi.mock('../api/inventoryApi', () => ({
  inventoryApi: { listBalances: vi.fn(), receive: vi.fn(), issue: vi.fn(), adjust: vi.fn() },
}));

describe('InventoryBalancesPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt', tokenType: 'Bearer', expiresIn: 900,
      user: {
        id: 'u-1', email: 'admin@stockflow.local', firstName: 'Admin', lastName: 'User',
        status: 'ACTIVE', roles: ['ROLE_ADMIN'],
        permissions: ['INVENTORY_VIEW', 'INVENTORY_RECEIVE', 'INVENTORY_ISSUE', 'INVENTORY_ADJUST'],
        createdAt: '2026-12-28T00:00:00Z',
      },
    });
    vi.mocked(inventoryApi.listBalances).mockResolvedValue({
      content: [
        {
          id: 'bal-1', productId: 'prod-1', warehouseId: 'wh-1', binId: 'bin-a',
          unitOfMeasure: 'EACH', onHandQuantity: 75, reservedQuantity: 20, availableQuantity: 55,
          version: 2, updatedAt: '2026-12-28T00:00:00Z',
        },
      ],
      page: 0, size: 10, totalElements: 1, totalPages: 1, first: true, last: true,
    });
  });

  it('renders balances and permission-gated action buttons', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <AuthProvider>
            <InventoryBalancesPage />
          </AuthProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('prod-1')).toBeInTheDocument();
    expect(screen.getByText('55')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /receive stock/i })).toBeInTheDocument();
  });
});
