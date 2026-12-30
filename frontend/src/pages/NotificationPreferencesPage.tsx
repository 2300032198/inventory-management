import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { notificationApi } from '../api/notificationApi';
import { extractApiError } from '../api/client';

const EVENT_TYPES = [
  'PurchaseOrderSubmitted',
  'PurchaseOrderApproved',
  'PurchaseOrderRejected',
  'PurchaseOrderCancelled',
  'PurchaseOrderPartiallyReceived',
  'PurchaseOrderFullyReceived',
  'GoodsReceivingNoteAccepted',
  'GoodsReceivingNoteRejected',
  'LowStockDetected',
];

export function NotificationPreferencesPage() {
  const qc = useQueryClient();
  const [feedback, setFeedback] = useState<string | null>(null);

  const { data: prefs = [] } = useQuery({
    queryKey: ['notification-preferences'],
    queryFn: notificationApi.getPreferences,
  });

  const update = useMutation({
    mutationFn: notificationApi.updatePreference,
    onSuccess: (p) => {
      setFeedback(`Updated preference for ${p.eventType}`);
      qc.invalidateQueries({ queryKey: ['notification-preferences'] });
    },
    onError: (err) => setFeedback(extractApiError(err).message),
  });

  const byEvent = new Map(prefs.map((p) => [p.eventType, p]));

  return (
    <AppShell>
      <div className="mx-auto max-w-4xl space-y-6">
        <Link to="/notifications" className="inline-flex items-center gap-1.5 text-sm font-semibold text-forest hover:underline">
          <ArrowLeft className="h-4 w-4" /> Back to Notification Center
        </Link>

        <div>
          <h1 className="text-2xl font-bold tracking-tight text-charcoal">Notification Preferences</h1>
          <p className="mt-1 text-sm text-charcoal-muted">
            Configure per-event delivery channels for your account. Email preferences are persisted for future provider integration.
          </p>
        </div>

        {feedback && (
          <Card className="border-emerald-border bg-emerald-soft p-3 text-sm text-forest">{feedback}</Card>
        )}

        <Card className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-canvas text-xs uppercase text-charcoal-muted">
              <tr>
                <th className="px-4 py-3">Event Type</th>
                <th className="px-4 py-3 text-center">In-App</th>
                <th className="px-4 py-3 text-center">Email (Future)</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-canvas-border">
              {EVENT_TYPES.map((eventType) => {
                const current = byEvent.get(eventType);
                const inApp = current ? current.inAppEnabled : true;
                const email = current ? current.emailEnabled : false;
                return (
                  <tr key={eventType}>
                    <td className="px-4 py-3 font-medium text-charcoal">{eventType}</td>
                    <td className="px-4 py-3 text-center">
                      <input
                        type="checkbox"
                        checked={inApp}
                        onChange={(e) => update.mutate({ eventType, inAppEnabled: e.target.checked, emailEnabled: email })}
                        className="h-4 w-4 accent-emerald"
                      />
                    </td>
                    <td className="px-4 py-3 text-center">
                      <input
                        type="checkbox"
                        checked={email}
                        onChange={(e) => update.mutate({ eventType, inAppEnabled: inApp, emailEnabled: e.target.checked })}
                        className="h-4 w-4 accent-emerald"
                      />
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </Card>
      </div>
    </AppShell>
  );
}
