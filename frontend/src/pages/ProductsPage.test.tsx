import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../context/AuthContext';
import { ProductsPage } from './ProductsPage';
import { authApi } from '../api/authApi';
import { categoryApi, productApi } from '../api/productApi';
import type { UserProfile } from '../types/auth';

vi.mock('../api/authApi', () => ({
  authApi: { login: vi.fn(), refresh: vi.fn(), logout: vi.fn(), getCurrentUser: vi.fn() },
}));

vi.mock('../api/productApi', () => ({
  productApi: { list: vi.fn(), deactivate: vi.fn() },
  categoryApi: { list: vi.fn() },
}));

const adminUser: UserProfile = {
  id: 'u-1',
  email: 'admin@stockflow.local',
  firstName: 'Admin',
  lastName: 'User',
  status: 'ACTIVE',
  roles: ['ROLE_ADMIN'],
  permissions: ['PRODUCTS_READ', 'PRODUCTS_CREATE', 'PRODUCTS_UPDATE', 'PRODUCTS_DELETE'],
  createdAt: '2026-12-28T00:00:00Z',
};

const viewerUser: UserProfile = {
  ...adminUser,
  id: 'u-2',
  roles: ['ROLE_VIEWER'],
  permissions: ['PRODUCTS_READ'],
};

function renderPage() {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={qc}>
      <MemoryRouter>
        <AuthProvider>
          <ProductsPage />
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('ProductsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(categoryApi.list).mockResolvedValue([
      {
        id: 'cat-1',
        name: 'Scanners',
        slug: 'scanners',
        description: null,
        parentCategoryId: null,
        parentCategoryName: null,
        active: true,
        createdAt: '2026-12-28T00:00:00Z',
        updatedAt: '2026-12-28T00:00:00Z',
      },
    ]);
    vi.mocked(productApi.list).mockResolvedValue({
      content: [
        {
          id: 'p-1',
          name: 'Handheld Barcode Scanner',
          description: null,
          sku: 'SF-SCN-100',
          barcode: '123456789012',
          categoryId: 'cat-1',
          categoryName: 'Scanners',
          brand: 'Zebra',
          unitOfMeasure: 'EACH',
          productType: 'PHYSICAL',
          image: null,
          active: true,
          createdAt: '2026-12-28T00:00:00Z',
          updatedAt: '2026-12-28T00:00:00Z',
          createdBy: 'u-1',
          updatedBy: 'u-1',
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
  });

  it('renders products and Add Product button for admin', async () => {
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt', tokenType: 'Bearer', expiresIn: 900, user: adminUser,
    });

    renderPage();

    expect(await screen.findByText('Handheld Barcode Scanner')).toBeInTheDocument();
    expect(screen.getByText('SF-SCN-100')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /add product/i })).toBeInTheDocument();
  });

  it('hides mutation actions for read-only viewer and supports search', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt', tokenType: 'Bearer', expiresIn: 900, user: viewerUser,
    });

    renderPage();

    expect(await screen.findByText('Handheld Barcode Scanner')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /add product/i })).not.toBeInTheDocument();

    await user.type(screen.getByLabelText(/search products/i), 'zebra');
    await waitFor(() =>
      expect(productApi.list).toHaveBeenCalledWith(expect.objectContaining({ search: 'zebra' })),
    );
  });
});
