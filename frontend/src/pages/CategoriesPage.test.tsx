import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../context/AuthContext';
import { CategoriesPage } from './CategoriesPage';
import { authApi } from '../api/authApi';
import { categoryApi } from '../api/productApi';
import type { UserProfile } from '../types/auth';

vi.mock('../api/authApi', () => ({
  authApi: { login: vi.fn(), refresh: vi.fn(), logout: vi.fn(), getCurrentUser: vi.fn() },
}));

vi.mock('../api/productApi', () => ({
  categoryApi: {
    list: vi.fn(),
    getHierarchy: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    deactivate: vi.fn(),
  },
}));

const adminUser: UserProfile = {
  id: 'u-1',
  email: 'admin@stockflow.local',
  firstName: 'Admin',
  lastName: 'User',
  status: 'ACTIVE',
  roles: ['ROLE_ADMIN'],
  permissions: ['PRODUCTS_READ', 'CATEGORIES_MANAGE'],
  createdAt: '2026-12-28T00:00:00Z',
};

describe('CategoriesPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt', tokenType: 'Bearer', expiresIn: 900, user: adminUser,
    });
    vi.mocked(categoryApi.list).mockResolvedValue([
      {
        id: 'c-1',
        name: 'Electronics',
        slug: 'electronics',
        description: null,
        parentCategoryId: null,
        parentCategoryName: null,
        active: true,
        createdAt: '2026-12-28T00:00:00Z',
        updatedAt: '2026-12-28T00:00:00Z',
      },
    ]);
    vi.mocked(categoryApi.getHierarchy).mockResolvedValue([
      {
        id: 'c-1',
        name: 'Electronics',
        slug: 'electronics',
        description: null,
        parentCategoryId: null,
        active: true,
        children: [],
      },
    ]);
    vi.mocked(categoryApi.create).mockResolvedValue({
      id: 'c-2',
      name: 'Scanners',
      slug: 'scanners',
      description: null,
      parentCategoryId: 'c-1',
      parentCategoryName: 'Electronics',
      active: true,
      createdAt: '2026-12-28T00:00:00Z',
      updatedAt: '2026-12-28T00:00:00Z',
    });
  });

  it('renders hierarchy and validates/submits new category', async () => {
    const user = userEvent.setup();
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <AuthProvider>
            <CategoriesPage />
          </AuthProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect((await screen.findAllByText('Electronics')).length).toBeGreaterThanOrEqual(1);

    await user.click(screen.getByRole('button', { name: /create category/i }));
    expect(await screen.findByText(/category name is required/i)).toBeInTheDocument();

    await user.type(screen.getByLabelText(/^name$/i), 'Scanners');
    await user.click(screen.getByRole('button', { name: /create category/i }));

    await waitFor(() =>
      expect(categoryApi.create).toHaveBeenCalledWith(expect.objectContaining({ name: 'Scanners' })),
    );
  });
});
