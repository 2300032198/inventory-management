import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LoginPage } from './LoginPage';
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

const mockUser: UserProfile = {
  id: 'u-1',
  email: 'admin@stockflow.local',
  firstName: 'System',
  lastName: 'Administrator',
  status: 'ACTIVE',
  roles: ['ROLE_ADMIN'],
  permissions: ['DASHBOARD_READ', 'USERS_READ'],
  createdAt: '2026-12-28T00:00:00Z',
};

function renderLogin() {
  return render(
    <MemoryRouter initialEntries={['/login']}>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/dashboard" element={<div>Dashboard Loaded</div>} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  );
}

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(authApi.refresh).mockRejectedValue(new Error('No session'));
  });

  it('renders login form and validates empty/invalid inputs', async () => {
    const user = userEvent.setup();
    renderLogin();

    await waitFor(() => expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument());

    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(await screen.findByText(/email is required/i)).toBeInTheDocument();
    expect(await screen.findByText(/password is required/i)).toBeInTheDocument();

    await user.type(screen.getByLabelText(/email address/i), 'invalid-email');
    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(await screen.findByText(/valid email address/i)).toBeInTheDocument();
  });

  it('authenticates successfully and redirects to dashboard', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.login).mockResolvedValue({
      accessToken: 'jwt-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: mockUser,
    });

    renderLogin();
    await waitFor(() => expect(screen.getByLabelText(/email address/i)).toBeInTheDocument());

    await user.type(screen.getByLabelText(/email address/i), 'admin@stockflow.local');
    await user.type(screen.getByLabelText(/password/i), 'StrongAdmin#123');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Dashboard Loaded')).toBeInTheDocument();
    expect(authApi.login).toHaveBeenCalledWith({
      email: 'admin@stockflow.local',
      password: 'StrongAdmin#123',
    });
  });

  it('shows server error message on invalid credentials', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.login).mockRejectedValue({
      isAxiosError: true,
      response: {
        status: 401,
        data: { status: 401, code: 'AUTH_INVALID_CREDENTIALS', message: 'Invalid email or password.' },
      },
    });

    renderLogin();
    await waitFor(() => expect(screen.getByLabelText(/email address/i)).toBeInTheDocument());

    await user.type(screen.getByLabelText(/email address/i), 'admin@stockflow.local');
    await user.type(screen.getByLabelText(/password/i), 'WrongPassword!');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password.');
  });
});
