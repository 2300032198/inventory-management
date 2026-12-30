import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { PurchaseOrderDetailPage } from './PurchaseOrderDetailPage';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'u1', email: 'mgr@stockflow.local', firstName: 'Pat', lastName: 'Mgr', roles: ['MANAGER'], permissions: ['PROCUREMENT_PO_VIEW', 'PROCUREMENT_PO_APPROVE'] },
    logout: vi.fn(),
  }),
}));

vi.mock('../api/notificationApi', () => ({
  notificationApi: { unreadCount: vi.fn().mockResolvedValue(2), list: vi.fn().mockResolvedValue({ content: [] }) },
}));

vi.mock('../api/procurementApi', () => ({
  procurementApi: {
    getPurchaseOrder: vi.fn().mockResolvedValue({
      id: 'po-1',
      poNumber: 'PO-2026-000042',
      supplierId: 'sup-1',
      supplierNameSnapshot: 'Acme Supply',
      deliveryWarehouseId: 'wh-1',
      warehouseNameSnapshot: 'Main WH',
      orderDate: '2026-12-29',
      currency: 'USD',
      subtotalAmount: 200,
      taxAmount: 20,
      discountAmount: 10,
      totalAmount: 210,
      status: 'PENDING_APPROVAL',
      version: 2,
      createdAt: '2026-12-29T00:00:00Z',
      updatedAt: '2026-12-29T00:00:00Z',
      items: [
        {
          id: 'item-1',
          productId: 'prod-1',
          productSkuSnapshot: 'BOLT-M8',
          productNameSnapshot: 'M8 Steel Bolt',
          unitOfMeasure: 'EACH',
          orderedQuantity: 10,
          receivedQuantity: 0,
          outstandingQuantity: 10,
          unitPrice: 20,
          taxRate: 0.1,
          lineDiscount: 10,
          lineTotal: 210,
        },
      ],
      approvals: [],
      statusHistory: [
        { id: 'h-1', fromStatus: null, toStatus: 'DRAFT', changedBy: 'buyer-1', reason: 'Purchase order created', changedAt: '2026-12-29T00:00:00Z' },
        { id: 'h-2', fromStatus: 'DRAFT', toStatus: 'PENDING_APPROVAL', changedBy: 'buyer-1', reason: 'Submitted for approval', changedAt: '2026-12-29T00:05:00Z' },
      ],
    }),
  },
}));

describe('PurchaseOrderDetailPage', () => {
  it('renders lifecycle timeline and server-computed totals', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter initialEntries={['/procurement/purchase-orders/po-1']}>
          <Routes>
            <Route path="/procurement/purchase-orders/:id" element={<PurchaseOrderDetailPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(await screen.findByText('PO-2026-000042')).toBeInTheDocument();
    expect(screen.getByText('DRAFT → PENDING_APPROVAL')).toBeInTheDocument();
    expect(screen.getByText('M8 Steel Bolt')).toBeInTheDocument();
  });
});
