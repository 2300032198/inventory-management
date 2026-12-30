import { apiClient } from './client';
import type { AuthResponse, LoginCredentials, UserProfile } from '../types/auth';

export const authApi = {
  async login(credentials: LoginCredentials): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/api/v1/auth/login', credentials);
    return data;
  },

  async refresh(): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/api/v1/auth/refresh');
    return data;
  },

  async logout(): Promise<void> {
    await apiClient.post('/api/v1/auth/logout');
  },

  async getCurrentUser(): Promise<UserProfile> {
    const { data } = await apiClient.get<UserProfile>('/api/v1/auth/me');
    return data;
  },
};
