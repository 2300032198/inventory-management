import { describe, expect, it, vi, beforeEach } from 'vitest';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { ProtectedRoute } from './ProtectedRoute';
import { DashboardPage } from '../pages/DashboardPage';
import { UnauthorizedPage } from '../pages/UnauthorizedPage';
import { NotFoundPage } from '../pages/NotFoundPage';
import { authApi } from '../api/authApi';
import type { UserProfile } from '../types/auth';

vi.mock('../api/authApi', () => ({
  authApi: {
    login: vi.fn(),
    refresh: vi.fn(),
    logout: vi.fn(),
    getCurrentUser: vi.fn(),
  },
}));

const viewerUser: UserProfile = {
  id: 'u-2',
  email: 'viewer@stockflow.local',
  firstName: 'Viewer',
  lastName: 'User',
  status: 'ACTIVE',
  roles: ['ROLE_VIEWER'],
  permissions: ['DASHBOARD_READ'],
  createdAt: '2026-12-28T00:00:00Z',
};

describe('ProtectedRoute and Session Lifecycle', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('redirects unauthenticated user to /login', async () => {
    vi.mocked(authApi.refresh).mockRejectedValue(new Error('No cookie'));

    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Login Screen</div>} />
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(await screen.findByText('Login Screen')).toBeInTheDocument();
  });

  it('redirects user lacking required role to /unauthorized', async () => {
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: viewerUser,
    });

    render(
      <MemoryRouter initialEntries={['/admin']}>
        <AuthProvider>
          <Routes>
            <Route path="/unauthorized" element={<UnauthorizedPage />} />
            <Route
              path="/admin"
              element={
                <ProtectedRoute requiredRoles={['ROLE_ADMIN']}>
                  <div>Admin Only</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(await screen.findByText(/access denied/i)).toBeInTheDocument();
  });

  it('renders dashboard for authenticated user and supports logout', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.refresh).mockResolvedValue({
      accessToken: 'jwt-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: viewerUser,
    });
    vi.mocked(authApi.logout).mockResolvedValue(undefined);

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
      <MemoryRouter initialEntries={['/dashboard']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Login Screen</div>} />
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText(/welcome back, viewer/i)).toBeInTheDocument();

    // Open profile menu & click Sign out
    await user.click(screen.getByRole('button', { name: /viewer user/i }));
    await user.click(screen.getByRole('menuitem', { name: /sign out/i }));

    await waitFor(() => expect(screen.getByText('Login Screen')).toBeInTheDocument());
    expect(authApi.logout).toHaveBeenCalledTimes(1);
  });
});
