import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, PackageCheck, X } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { EmptyState } from '../components/ui/EmptyState';
import { procurementApi } from '../api/procurementApi';
import { extractApiError } from '../api/client';
import type { GrnStatus } from '../types/procurement';

const GRN_TONE: Record<GrnStatus, BadgeTone> = {
  DRAFT: 'neutral',
  SUBMITTED: 'warning',
  ACCEPTED: 'emerald',
  REJECTED: 'danger',
  CANCELLED: 'danger',
};

export function GrnsPage() {
  const qc = useQueryClient();
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  const { data, isLoading, isError } = useQuery({
    queryKey: ['grns'],
    queryFn: () => procurementApi.listGrns(),
  });

  const decisionMutation = useMutation({
    mutationFn: (args: { id: string; decision: 'accept' | 'reject' }) =>
      args.decision === 'accept' ? procurementApi.acceptGrn(args.id) : procurementApi.rejectGrn(args.id),
    onSuccess: (grn) => {
      setFeedback({ type: 'ok', msg: `${grn.grnNumber} updated to ${grn.status}` });
      qc.invalidateQueries({ queryKey: ['grns'] });
      qc.invalidateQueries({ queryKey: ['purchase-orders'] });
      qc.invalidateQueries({ queryKey: ['procurement-summary'] });
    },
    onError: (err) => setFeedback({ type: 'err', msg: extractApiError(err).message }),
  });

  const grns = data?.content ?? [];

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-charcoal">Goods Receiving Notes</h1>
          <p className="mt-1 text-sm text-charcoal-muted">
            Inspect incoming deliveries, enforce quantity reconciliation, and sync accepted stock to InventoryService.
          </p>
        </div>

        {feedback && (
          <Card
            className={`p-3 text-sm ${
              feedback.type === 'ok'
                ? 'border-emerald-border bg-emerald-soft text-forest'
                : 'border-danger-border bg-danger-soft text-danger-text'
            }`}
          >
            {feedback.msg}
          </Card>
        )}

        {isError ? (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">
            Failed to load goods receiving notes.
          </Card>
        ) : isLoading ? (
          <Card className="p-8 text-center text-sm text-charcoal-muted">Loading GRNs...</Card>
        ) : grns.length === 0 ? (
          <EmptyState
            icon={PackageCheck}
            title="No goods receiving notes yet"
            description="GRNs created against approved purchase orders will appear here for inspection and inventory sync."
          />
        ) : (
          <Card className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-canvas-border bg-canvas text-xs uppercase text-charcoal-muted">
                <tr>
                  <th className="px-4 py-3">GRN Number</th>
                  <th className="px-4 py-3">PO Number</th>
                  <th className="px-4 py-3">Items</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Inventory Sync</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-canvas-border">
                {grns.map((grn) => (
                  <tr key={grn.id} className="hover:bg-canvas/50">
                    <td className="px-4 py-3 font-semibold text-charcoal">
                      <Link to={`/procurement/grns/${grn.id}`} className="text-forest hover:underline">
                        {grn.grnNumber}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-charcoal-secondary">{grn.poNumber}</td>
                    <td className="px-4 py-3 text-charcoal-secondary">{grn.items.length}</td>
                    <td className="px-4 py-3">
                      <Badge tone={GRN_TONE[grn.status]}>{grn.status}</Badge>
                    </td>
                    <td className="px-4 py-3">
                      {grn.receipts.length === 0 ? (
                        <span className="text-xs text-charcoal-muted">—</span>
                      ) : (
                        <div className="flex flex-wrap gap-1">
                          {grn.receipts.map((r) => (
                            <Badge
                              key={r.id}
                              tone={
                                r.integrationStatus === 'SUCCEEDED'
                                  ? 'emerald'
                                  : r.integrationStatus === 'FAILED'
                                    ? 'danger'
                                    : 'warning'
                              }
                            >
                              {r.integrationStatus}
                            </Badge>
                          ))}
                        </div>
                      )}
                    </td>
                    <td className="px-4 py-3 text-right">
                      {(grn.status === 'DRAFT' || grn.status === 'SUBMITTED') && (
                        <div className="inline-flex gap-1.5">
                          <Button
                            className="px-2.5 py-1 text-xs"
                            onClick={() => decisionMutation.mutate({ id: grn.id, decision: 'accept' })}
                          >
                            <Check className="h-3 w-3" /> Accept
                          </Button>
                          <Button
                            variant="danger"
                            className="px-2.5 py-1 text-xs"
                            onClick={() => decisionMutation.mutate({ id: grn.id, decision: 'reject' })}
                          >
                            <X className="h-3 w-3" /> Reject
                          </Button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </Card>
        )}
      </div>
    </AppShell>
  );
}
