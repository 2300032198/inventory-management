import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ClipboardCheck } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { inventoryApi } from '../api/inventoryApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function ReservationsPage() {
  const { hasRole, hasPermission } = useAuth();
  const qc = useQueryClient();
  const canRelease = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_RELEASE');
  const canConsume = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_CONSUME');

  const query = useQuery({
    queryKey: ['inventory-reservations'],
    queryFn: () => inventoryApi.listReservations(),
  });

  const releaseMut = useMutation({
    mutationFn: (id: string) => inventoryApi.releaseReservation(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['inventory-reservations'] }),
  });

  const consumeMut = useMutation({
    mutationFn: (id: string) => inventoryApi.consumeReservation(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['inventory-reservations'] }),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Reservations</h1>
          <p className="mt-1 text-sm text-charcoal-muted">Allocated stock holds with partial release, consumption, and expiry handling.</p>
        </div>

        {(query.isError || releaseMut.isError || consumeMut.isError) && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{extractApiError(query.error ?? releaseMut.error ?? consumeMut.error).message}</span>
          </div>
        )}

        <Card className="overflow-hidden">
          {query.isLoading ? (
            <p className="py-16 text-center text-sm text-charcoal-muted">Loading reservations…</p>
          ) : !query.data || query.data.content.length === 0 ? (
            <div className="p-6"><EmptyState icon={ClipboardCheck} title="No reservations" description="Reservations allocate available stock without decrementing physical on-hand until consumed." /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[740px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                    <th className="px-5 py-3">Reservation #</th>
                    <th className="px-5 py-3">Reference</th>
                    <th className="px-5 py-3">Items</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-canvas-border">
                  {query.data.content.map((r) => {
                    const active = r.status === 'ACTIVE' || r.status === 'PARTIALLY_CONSUMED';
                    return (
                      <tr key={r.id} className="hover:bg-canvas/70">
                        <td className="px-5 py-3.5 font-mono text-xs font-semibold text-charcoal">{r.reservationNumber}</td>
                        <td className="px-5 py-3.5 text-xs text-charcoal-secondary">{r.referenceType}: {r.referenceId}</td>
                        <td className="px-5 py-3.5 text-xs text-charcoal">{r.items.length} line(s)</td>
                        <td className="px-5 py-3.5"><Badge tone={active ? 'warning' : 'emerald'}>{r.status}</Badge></td>
                        <td className="px-5 py-3.5">
                          <div className="flex justify-end gap-2">
                            {active && canRelease && <Button variant="secondary" className="px-2.5 py-1 text-xs" onClick={() => releaseMut.mutate(r.id)}>Release</Button>}
                            {active && canConsume && <Button variant="primary" className="px-2.5 py-1 text-xs" onClick={() => consumeMut.mutate(r.id)}>Consume</Button>}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      </div>
    </AppShell>
  );
}
