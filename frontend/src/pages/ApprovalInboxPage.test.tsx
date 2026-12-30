import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ApprovalInboxPage } from './ApprovalInboxPage';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'u1', email: 'mgr@stockflow.local', firstName: 'Pat', lastName: 'Mgr', roles: ['MANAGER'], permissions: ['PROCUREMENT_PO_VIEW', 'PROCUREMENT_PO_APPROVE'] },
    logout: vi.fn(),
  }),
}));

vi.mock('../api/notificationApi', () => ({
  notificationApi: { unreadCount: vi.fn().mockResolvedValue(1), list: vi.fn().mockResolvedValue({ content: [] }) },
}));

vi.mock('../api/procurementApi', () => ({
  procurementApi: {
    listPurchaseOrders: vi.fn().mockResolvedValue({
      content: [
        {
          id: 'po-7',
          poNumber: 'PO-2026-000007',
          supplierId: 'sup-7',
          supplierNameSnapshot: 'Vertex Logistics',
          deliveryWarehouseId: 'wh-1',
          orderDate: '2026-12-29',
          currency: 'USD',
          subtotalAmount: 500,
          taxAmount: 0,
          discountAmount: 0,
          totalAmount: 500,
          status: 'PENDING_APPROVAL',
          version: 1,
          createdAt: '2026-12-29T00:00:00Z',
          updatedAt: '2026-12-29T00:00:00Z',
          createdBy: 'buyer-2',
          items: [],
          approvals: [],
          statusHistory: [],
        },
      ],
      page: 0,
      size: 50,
      totalElements: 1,
      totalPages: 1,
    }),
  },
}));

describe('ApprovalInboxPage', () => {
  it('renders pending approvals with decision buttons', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <ApprovalInboxPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(await screen.findByText('PO-2026-000007')).toBeInTheDocument();
    expect(screen.getByText('1 Pending')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /approve/i })).toBeInTheDocument();
  });
});
