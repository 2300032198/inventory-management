import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bell, CheckCheck } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { EmptyState } from '../components/ui/EmptyState';
import { notificationApi } from '../api/notificationApi';
import type { NotificationSeverity } from '../types/notification';

const SEVERITY_TONE: Record<NotificationSeverity, BadgeTone> = {
  INFO: 'forest',
  SUCCESS: 'emerald',
  WARNING: 'warning',
  ERROR: 'danger',
};

export function NotificationsPage() {
  const qc = useQueryClient();
  const [unreadOnly, setUnreadOnly] = useState(false);

  const { data, isLoading, isError } = useQuery({
    queryKey: ['notifications', unreadOnly],
    queryFn: () => notificationApi.list({ unreadOnly: unreadOnly || undefined }),
  });

  const markReadMutation = useMutation({
    mutationFn: (id: string) => notificationApi.markRead(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['notifications-unread-count'] });
    },
  });

  const markAllMutation = useMutation({
    mutationFn: notificationApi.markAllRead,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['notifications-unread-count'] });
    },
  });

  const items = data?.content ?? [];

  return (
    <AppShell>
      <div className="mx-auto max-w-4xl space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-charcoal">Notification Center</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Procurement approvals, receiving updates, and inventory alerts scoped to your account.
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Button
              variant={unreadOnly ? 'forest' : 'secondary'}
              className="px-3 py-2 text-xs"
              onClick={() => setUnreadOnly((v) => !v)}
            >
              {unreadOnly ? 'Showing Unread' : 'Unread Only'}
            </Button>
            <Button
              variant="secondary"
              className="px-3 py-2 text-xs"
              loading={markAllMutation.isPending}
              onClick={() => markAllMutation.mutate()}
            >
              <CheckCheck className="h-4 w-4" /> Mark All Read
            </Button>
          </div>
        </div>

        {isError ? (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">
            Unable to load notifications.
          </Card>
        ) : isLoading ? (
          <Card className="p-8 text-center text-sm text-charcoal-muted">Loading notifications...</Card>
        ) : items.length === 0 ? (
          <EmptyState
            icon={Bell}
            title="All caught up"
            description="No notifications match your current filter."
          />
        ) : (
          <div className="space-y-3">
            {items.map((n) => (
              <Card
                key={n.id}
                className={`flex items-start justify-between gap-4 p-4 ${
                  n.read ? 'bg-white' : 'border-emerald-border bg-emerald-soft/40'
                }`}
              >
                <div className="flex items-start gap-3">
                  <div className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-forest-muted text-forest">
                    <Bell className="h-4 w-4" />
                  </div>
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="text-sm font-semibold text-charcoal">{n.title}</p>
                      <Badge tone={SEVERITY_TONE[n.severity]}>{n.severity}</Badge>
                      {!n.read && <Badge tone="emerald">Unread</Badge>}
                    </div>
                    <p className="mt-1 text-sm text-charcoal-secondary">{n.message}</p>
                    <p className="mt-1 text-xs text-charcoal-muted">
                      {new Date(n.createdAt).toLocaleString()} · {n.eventType}
                    </p>
                  </div>
                </div>
                {!n.read && (
                  <Button
                    variant="secondary"
                    className="shrink-0 px-2.5 py-1 text-xs"
                    onClick={() => markReadMutation.mutate(n.id)}
                  >
                    Mark read
                  </Button>
                )}
              </Card>
            ))}
          </div>
        )}
      </div>
    </AppShell>
  );
}
