import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowLeftRight } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { inventoryApi } from '../api/inventoryApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function TransfersPage() {
  const { hasRole, hasPermission } = useAuth();
  const qc = useQueryClient();
  const canApprove = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_TRANSFER_APPROVE');
  const canDispatch = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_TRANSFER_DISPATCH');
  const canReceive = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_TRANSFER_RECEIVE');

  const query = useQuery({
    queryKey: ['inventory-transfers'],
    queryFn: () => inventoryApi.listTransfers(),
  });

  const approveMut = useMutation({
    mutationFn: (id: string) => inventoryApi.approveTransfer(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['inventory-transfers'] }),
  });

  const dispatchMut = useMutation({
    mutationFn: (id: string) => inventoryApi.dispatchTransfer(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['inventory-transfers'] }),
  });

  const receiveMut = useMutation({
    mutationFn: (t: { id: string; items: { id: string; inTransitQuantity: number }[] }) =>
      inventoryApi.receiveTransfer(
        t.id,
        t.items.filter((i) => i.inTransitQuantity > 0).map((i) => ({ transferItemId: i.id, receivedQuantity: i.inTransitQuantity })),
      ),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['inventory-transfers'] }),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Stock Transfers</h1>
          <p className="mt-1 text-sm text-charcoal-muted">Inter-warehouse and bin-to-bin transfers with explicit in-transit tracking.</p>
        </div>

        {query.isError && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{extractApiError(query.error).message}</span>
          </div>
        )}

        <Card className="overflow-hidden">
          {query.isLoading ? (
            <p className="py-16 text-center text-sm text-charcoal-muted">Loading transfers…</p>
          ) : !query.data || query.data.content.length === 0 ? (
            <div className="p-6"><EmptyState icon={ArrowLeftRight} title="No stock transfers" description="In-transit quantities remain excluded from available stock until accepted at the destination." /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[780px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                    <th className="px-5 py-3">Transfer #</th>
                    <th className="px-5 py-3">Source → Dest</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-canvas-border">
                  {query.data.content.map((t) => (
                    <tr key={t.id} className="hover:bg-canvas/70">
                      <td className="px-5 py-3.5 font-mono text-xs font-semibold text-charcoal">{t.transferNumber}</td>
                      <td className="px-5 py-3.5 font-mono text-xs text-charcoal-secondary">{t.sourceWarehouseId} → {t.destinationWarehouseId}</td>
                      <td className="px-5 py-3.5"><Badge tone={t.status === 'COMPLETED' ? 'emerald' : t.status === 'IN_TRANSIT' ? 'orange' : 'forest'}>{t.status}</Badge></td>
                      <td className="px-5 py-3.5">
                        <div className="flex justify-end gap-2">
                          {(t.status === 'DRAFT' || t.status === 'REQUESTED') && canApprove && (
                            <Button variant="secondary" className="px-2.5 py-1 text-xs" onClick={() => approveMut.mutate(t.id)}>Approve</Button>
                          )}
                          {t.status === 'APPROVED' && canDispatch && (
                            <Button variant="forest" className="px-2.5 py-1 text-xs" onClick={() => dispatchMut.mutate(t.id)}>Dispatch</Button>
                          )}
                          {(t.status === 'IN_TRANSIT' || t.status === 'PARTIALLY_RECEIVED') && canReceive && (
                            <Button variant="primary" className="px-2.5 py-1 text-xs" onClick={() => receiveMut.mutate(t)}>Receive Remaining</Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      </div>
    </AppShell>
  );
}
