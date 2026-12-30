import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bell, CheckCheck, Settings } from 'lucide-react';
import { notificationApi } from '../api/notificationApi';
import type { NotificationItem } from '../types/notification';

function resolveTargetLink(n: NotificationItem): string | null {
  if (!n.referenceId) return null;
  if (n.referenceType === 'PURCHASE_ORDER') return `/procurement/purchase-orders/${n.referenceId}`;
  if (n.referenceType === 'GRN') return `/procurement/grns/${n.referenceId}`;
  if (n.referenceType === 'INVENTORY') return '/inventory/balances';
  return null;
}

export function NotificationBellDropdown() {
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);

  const { data: unreadCount = 0 } = useQuery({
    queryKey: ['notifications-unread-count'],
    queryFn: notificationApi.unreadCount,
    refetchInterval: 60000,
    retry: false,
  });

  const { data: recent } = useQuery({
    queryKey: ['notifications-recent'],
    queryFn: () => notificationApi.list({ page: 0, size: 5 }),
    enabled: open,
    retry: false,
  });

  const markRead = useMutation({
    mutationFn: (id: string) => notificationApi.markRead(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications-unread-count'] });
      qc.invalidateQueries({ queryKey: ['notifications-recent'] });
      qc.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const markAll = useMutation({
    mutationFn: notificationApi.markAllRead,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications-unread-count'] });
      qc.invalidateQueries({ queryKey: ['notifications-recent'] });
      qc.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const items = recent?.content ?? [];

  return (
    <div className="relative">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className="relative flex h-9 w-9 items-center justify-center rounded-lg border border-canvas-border bg-white text-charcoal transition-colors hover:bg-canvas"
        aria-label="Open notifications"
        aria-expanded={open}
      >
        <Bell className="h-4 w-4" />
        {unreadCount > 0 && (
          <span className="absolute -right-1 -top-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-danger px-1 text-[10px] font-bold text-white">
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 z-30 mt-2 w-80 rounded-card border border-canvas-border bg-white shadow-elevated">
          <div className="flex items-center justify-between border-b border-canvas-border px-4 py-3">
            <p className="text-xs font-semibold uppercase tracking-wide text-charcoal">Notifications</p>
            <div className="flex items-center gap-2">
              {unreadCount > 0 && (
                <button
                  type="button"
                  onClick={() => markAll.mutate()}
                  className="inline-flex items-center gap-1 text-[11px] font-semibold text-emerald hover:underline"
                >
                  <CheckCheck className="h-3 w-3" /> Read all
                </button>
              )}
              <Link
                to="/notifications/preferences"
                onClick={() => setOpen(false)}
                className="text-charcoal-muted hover:text-charcoal"
                aria-label="Notification preferences"
              >
                <Settings className="h-3.5 w-3.5" />
              </Link>
            </div>
          </div>

          <div className="max-h-80 divide-y divide-canvas-border overflow-y-auto">
            {items.length === 0 ? (
              <p className="px-4 py-6 text-center text-xs text-charcoal-muted">No recent notifications.</p>
            ) : (
              items.map((n) => {
                const target = resolveTargetLink(n);
                return (
                  <div
                    key={n.id}
                    className={`px-4 py-3 text-xs ${n.read ? 'bg-white' : 'bg-emerald-soft/40'}`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <p className="font-semibold text-charcoal">{n.title}</p>
                      {!n.read && (
                        <button
                          type="button"
                          onClick={() => markRead.mutate(n.id)}
                          className="shrink-0 text-[10px] font-semibold text-emerald hover:underline"
                        >
                          Mark read
                        </button>
                      )}
                    </div>
                    <p className="mt-0.5 text-charcoal-secondary">{n.message}</p>
                    <div className="mt-1 flex items-center justify-between text-[10px] text-charcoal-muted">
                      <span>{new Date(n.createdAt).toLocaleString()}</span>
                      {target && (
                        <Link
                          to={target}
                          onClick={() => setOpen(false)}
                          className="font-semibold text-forest hover:underline"
                        >
                          View record
                        </Link>
                      )}
                    </div>
                  </div>
                );
              })
            )}
          </div>

          <div className="border-t border-canvas-border px-4 py-2 text-center">
            <Link
              to="/notifications"
              onClick={() => setOpen(false)}
              className="text-xs font-semibold text-emerald hover:underline"
            >
              Open Notification Center
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}
