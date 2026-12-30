import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, Search, X } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { EmptyState } from '../components/ui/EmptyState';
import { procurementApi } from '../api/procurementApi';
import { extractApiError } from '../api/client';

export function ApprovalInboxPage() {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [minAmount, setMinAmount] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  const { data, isLoading, isError } = useQuery({
    queryKey: ['approval-inbox', search],
    queryFn: () => procurementApi.listPurchaseOrders({ status: 'PENDING_APPROVAL', search: search || undefined, size: 50 }),
  });

  const decide = useMutation({
    mutationFn: (args: { id: string; decision: 'approve' | 'reject'; version: number }) =>
      args.decision === 'approve'
        ? procurementApi.approvePurchaseOrder(args.id, 'Approved via Approval Inbox', args.version)
        : procurementApi.rejectPurchaseOrder(args.id, 'Rejected via Approval Inbox', args.version),
    onSuccess: (po) => {
      setFeedback({ type: 'ok', msg: `${po.poNumber} is now ${po.status}` });
      qc.invalidateQueries({ queryKey: ['approval-inbox'] });
      qc.invalidateQueries({ queryKey: ['purchase-orders'] });
      qc.invalidateQueries({ queryKey: ['procurement-summary'] });
      qc.invalidateQueries({ queryKey: ['procurement-analytics'] });
    },
    onError: (err) => setFeedback({ type: 'err', msg: extractApiError(err).message }),
  });

  const allPending = data?.content ?? [];
  const threshold = minAmount ? Number(minAmount) : 0;
  const filtered = allPending.filter((po) => Number(po.totalAmount) >= threshold);

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-charcoal">Approval Inbox</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Review pending purchase orders with optimistic version checks and server-side self-approval protection.
            </p>
          </div>
          <Badge tone={filtered.length > 0 ? 'warning' : 'emerald'}>
            {filtered.length} Pending
          </Badge>
        </div>

        {feedback && (
          <Card className={`p-3 text-sm ${feedback.type === 'ok' ? 'border-emerald-border bg-emerald-soft text-forest' : 'border-danger-border bg-danger-soft text-danger-text'}`}>
            {feedback.msg}
          </Card>
        )}

        <Card className="p-4">
          <div className="flex flex-wrap gap-3">
            <div className="relative flex-1 min-w-[200px]">
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-charcoal-muted" />
              <input
                placeholder="Filter by PO number or supplier..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="w-full rounded-lg border border-canvas-border py-2 pl-9 pr-3 text-sm text-charcoal"
              />
            </div>
            <input
              type="number"
              min="0"
              placeholder="Min amount"
              value={minAmount}
              onChange={(e) => setMinAmount(e.target.value)}
              className="w-40 rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
            />
          </div>
        </Card>

        {isError ? (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">Failed to load approval queue.</Card>
        ) : isLoading ? (
          <Card className="p-8 text-center text-sm text-charcoal-muted">Loading approval inbox...</Card>
        ) : filtered.length === 0 ? (
          <EmptyState icon={Check} title="Inbox clear" description="No purchase orders are currently waiting for approval." />
        ) : (
          <div className="space-y-3">
            {filtered.map((po) => (
              <Card key={po.id} className="flex flex-wrap items-center justify-between gap-4 p-5">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <Link to={`/procurement/purchase-orders/${po.id}`} className="text-base font-bold text-forest hover:underline">
                      {po.poNumber}
                    </Link>
                    <Badge tone="warning">PENDING_APPROVAL</Badge>
                    <span className="text-xs text-charcoal-muted">v{po.version}</span>
                  </div>
                  <p className="text-sm text-charcoal-secondary">
                    Supplier: {po.supplierNameSnapshot || po.supplierId} · Total: <strong>{po.currency} {Number(po.totalAmount).toFixed(2)}</strong>
                  </p>
                  <p className="text-xs text-charcoal-muted">
                    Created by {po.createdBy || 'unknown'} on {new Date(po.createdAt).toLocaleString()} · Reason: PO approval required prior to GRN receiving
                  </p>
                </div>
                <div className="flex gap-2">
                  <Button
                    className="px-3 py-1.5 text-xs"
                    loading={decide.isPending}
                    onClick={() => decide.mutate({ id: po.id, decision: 'approve', version: po.version })}
                  >
                    <Check className="h-3.5 w-3.5" /> Approve
                  </Button>
                  <Button
                    variant="danger"
                    className="px-3 py-1.5 text-xs"
                    loading={decide.isPending}
                    onClick={() => decide.mutate({ id: po.id, decision: 'reject', version: po.version })}
                  >
                    <X className="h-3.5 w-3.5" /> Reject
                  </Button>
                </div>
              </Card>
            ))}
          </div>
        )}
      </div>
    </AppShell>
  );
}
