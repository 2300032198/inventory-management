export type NotificationChannel = 'IN_APP' | 'EMAIL';
export type NotificationSeverity = 'INFO' | 'SUCCESS' | 'WARNING' | 'ERROR';
export type DeliveryStatus = 'PENDING' | 'DELIVERED' | 'FAILED' | 'SKIPPED';

export interface NotificationItem {
  id: string;
  eventId?: string | null;
  eventType: string;
  channel: NotificationChannel;
  severity: NotificationSeverity;
  title: string;
  message: string;
  referenceType?: string | null;
  referenceId?: string | null;
  read: boolean;
  readAt?: string | null;
  deliveryStatus: DeliveryStatus;
  createdAt: string;
}

export interface NotificationPreference {
  id: string;
  eventType: string;
  inAppEnabled: boolean;
  emailEnabled: boolean;
  updatedAt: string;
}
