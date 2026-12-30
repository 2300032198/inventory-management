import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { PurchaseOrdersPage } from './PurchaseOrdersPage';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'u1', email: 'buyer@stockflow.local', firstName: 'Sam', lastName: 'Buyer', roles: ['BUYER'], permissions: ['PROCUREMENT_PO_VIEW', 'PROCUREMENT_PO_CREATE'] },
    logout: vi.fn(),
  }),
}));

vi.mock('../api/procurementApi', () => ({
  procurementApi: {
    listPurchaseOrders: vi.fn().mockResolvedValue({
      content: [
        {
          id: 'po-1',
          poNumber: 'PO-2026-000001',
          supplierId: 'sup-1',
          supplierNameSnapshot: 'Acme Industrial',
          deliveryWarehouseId: 'wh-1',
          orderDate: '2026-12-28',
          currency: 'USD',
          subtotalAmount: 100,
          taxAmount: 10,
          discountAmount: 0,
          totalAmount: 110,
          status: 'PENDING_APPROVAL',
          version: 1,
          createdAt: '2026-12-28T00:00:00Z',
          updatedAt: '2026-12-28T00:00:00Z',
          items: [],
          approvals: [],
          statusHistory: [],
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    }),
  },
}));

describe('PurchaseOrdersPage', () => {
  it('renders purchase orders from API', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <PurchaseOrdersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(await screen.findByText('PO-2026-000001')).toBeInTheDocument();
    expect(screen.getByText('Acme Industrial')).toBeInTheDocument();
    expect(screen.getByText('USD 110.00')).toBeInTheDocument();
  });
});
