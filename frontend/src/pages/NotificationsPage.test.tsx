import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { NotificationsPage } from './NotificationsPage';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'u1', email: 'buyer@stockflow.local', firstName: 'Sam', lastName: 'Buyer', roles: ['BUYER'], permissions: ['NOTIFICATION_VIEW', 'NOTIFICATION_MARK_READ'] },
    logout: vi.fn(),
  }),
}));

vi.mock('../api/notificationApi', () => ({
  notificationApi: {
    list: vi.fn().mockResolvedValue({
      content: [
        {
          id: 'n-1',
          eventType: 'PurchaseOrderApproved',
          channel: 'IN_APP',
          severity: 'SUCCESS',
          title: 'PO Approved',
          message: 'Purchase order PO-2026-000001 has been approved.',
          read: false,
          deliveryStatus: 'DELIVERED',
          createdAt: '2026-12-28T00:00:00Z',
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    }),
  },
}));

describe('NotificationsPage', () => {
  it('renders user notifications with unread badge', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <NotificationsPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(await screen.findByText('PO Approved')).toBeInTheDocument();
    expect(screen.getByText('Purchase order PO-2026-000001 has been approved.')).toBeInTheDocument();
    expect(screen.getByText('Unread')).toBeInTheDocument();
  });
});
