import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../context/AuthContext';
import { SuppliersPage } from './SuppliersPage';
import { authApi } from '../api/authApi';
import { supplierApi } from '../api/supplierApi';

vi.mock('../api/authApi', () => ({
  authApi: { login: vi.fn(), refresh: vi.fn(), logout: vi.fn(), getCurrentUser: vi.fn() },
}));

vi.mock('../api/supplierApi', () => ({
  supplierApi: { list: vi.fn(), changeStatus: vi.fn() },
}));

describe('SuppliersPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: {
        id: 'u-1', email: 'admin@stockflow.local', firstName: 'Admin', lastName: 'User',
        status: 'ACTIVE', roles: ['ROLE_ADMIN'], permissions: ['SUPPLIERS_VIEW', 'SUPPLIERS_CREATE'],
        createdAt: '2026-12-28T00:00:00Z',
      },
    });
    vi.mocked(supplierApi.list).mockResolvedValue({
      content: [
        {
          id: 's-1', supplierCode: 'SUP-100', legalName: 'Acme LLC', displayName: 'Acme Supplies',
          description: null, email: 'orders@acme.test', phone: null, website: null,
          taxIdentifier: null, registrationIdentifier: null, paymentTerms: 'NET 30',
          currency: 'USD', leadTimeDays: 7, status: 'ACTIVE', eligibleForProcurement: true,
          notes: null, version: 0, createdAt: '2026-12-28T00:00:00Z', updatedAt: '2026-12-28T00:00:00Z',
          createdBy: 'u-1', updatedBy: 'u-1', addresses: [], contacts: [], products: [],
        },
      ],
      page: 0, size: 10, totalElements: 1, totalPages: 1, first: true, last: true,
    });
  });

  it('renders suppliers and supports search', async () => {
    const user = userEvent.setup();
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <AuthProvider>
            <SuppliersPage />
          </AuthProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('Acme Supplies')).toBeInTheDocument();
    expect(screen.getByText('SUP-100')).toBeInTheDocument();
    await user.type(screen.getByLabelText(/search suppliers/i), 'acme');
    await waitFor(() => expect(supplierApi.list).toHaveBeenCalledWith(expect.objectContaining({ search: 'acme' })));
  });
});
