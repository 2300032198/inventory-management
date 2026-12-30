import { apiClient } from './client';
import type { PagedResponse } from '../types/procurement';
import type { NotificationItem, NotificationPreference } from '../types/notification';

export const notificationApi = {
  list: async (params?: { unreadOnly?: boolean; page?: number; size?: number }): Promise<PagedResponse<NotificationItem>> => {
    const res = await apiClient.get<PagedResponse<NotificationItem>>('/api/v1/notifications', { params });
    return res.data;
  },

  unreadCount: async (): Promise<number> => {
    const res = await apiClient.get<{ unreadCount: number }>('/api/v1/notifications/unread-count');
    return res.data.unreadCount;
  },

  markRead: async (id: string): Promise<NotificationItem> => {
    const res = await apiClient.post<NotificationItem>(`/api/v1/notifications/${id}/read`);
    return res.data;
  },

  markAllRead: async (): Promise<number> => {
    const res = await apiClient.post<{ updated: number }>('/api/v1/notifications/read-all');
    return res.data.updated;
  },

  getPreferences: async (): Promise<NotificationPreference[]> => {
    const res = await apiClient.get<NotificationPreference[]>('/api/v1/notifications/preferences');
    return res.data;
  },

  updatePreference: async (payload: {
    eventType: string;
    inAppEnabled: boolean;
    emailEnabled: boolean;
  }): Promise<NotificationPreference> => {
    const res = await apiClient.put<NotificationPreference>('/api/v1/notifications/preferences', payload);
    return res.data;
  },
};
