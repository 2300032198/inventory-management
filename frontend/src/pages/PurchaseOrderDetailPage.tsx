import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Check, Clock, Send, X } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { procurementApi } from '../api/procurementApi';
import { extractApiError } from '../api/client';
import type { PurchaseOrderStatus } from '../types/procurement';

const STATUS_TONE: Record<PurchaseOrderStatus, BadgeTone> = {
  DRAFT: 'neutral',
  PENDING_APPROVAL: 'warning',
  CHANGES_REQUESTED: 'orange',
  APPROVED: 'emerald',
  REJECTED: 'danger',
  PARTIALLY_RECEIVED: 'orange',
  FULLY_RECEIVED: 'forest',
  CLOSED: 'forest',
  CANCELLED: 'danger',
};

export function PurchaseOrderDetailPage() {
  const { id = '' } = useParams();
  const qc = useQueryClient();
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  const { data: po, isLoading, isError } = useQuery({
    queryKey: ['purchase-order', id],
    queryFn: () => procurementApi.getPurchaseOrder(id),
    enabled: Boolean(id),
  });

  const action = useMutation({
    mutationFn: async (type: 'submit' | 'approve' | 'reject' | 'cancel') => {
      if (type === 'submit') return procurementApi.submitPurchaseOrder(id);
      if (type === 'approve') return procurementApi.approvePurchaseOrder(id, 'Approved from PO detail', po?.version);
      if (type === 'reject') return procurementApi.rejectPurchaseOrder(id, 'Rejected from PO detail', po?.version);
      return procurementApi.cancelPurchaseOrder(id, 'Cancelled from PO detail');
    },
    onSuccess: (updated) => {
      setFeedback({ type: 'ok', msg: `${updated.poNumber} transitioned to ${updated.status}` });
      qc.invalidateQueries({ queryKey: ['purchase-order', id] });
      qc.invalidateQueries({ queryKey: ['purchase-orders'] });
      qc.invalidateQueries({ queryKey: ['procurement-summary'] });
      qc.invalidateQueries({ queryKey: ['procurement-analytics'] });
    },
    onError: (err) => setFeedback({ type: 'err', msg: extractApiError(err).message }),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <Link to="/procurement/purchase-orders" className="inline-flex items-center gap-1.5 text-sm font-semibold text-forest hover:underline">
          <ArrowLeft className="h-4 w-4" /> Back to Purchase Orders
        </Link>

        {isLoading ? (
          <Card className="p-8 text-center text-sm text-charcoal-muted">Loading purchase order...</Card>
        ) : isError || !po ? (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">
            Unable to load purchase order details.
          </Card>
        ) : (
          <>
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-3">
                  <h1 className="text-2xl font-bold tracking-tight text-charcoal">{po.poNumber}</h1>
                  <Badge tone={STATUS_TONE[po.status]}>{po.status}</Badge>
                </div>
                <p className="mt-1 text-sm text-charcoal-muted">
                  Supplier: {po.supplierNameSnapshot || po.supplierId} · Warehouse: {po.warehouseNameSnapshot || po.deliveryWarehouseId} · Version v{po.version}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                {po.status === 'DRAFT' && (
                  <Button onClick={() => action.mutate('submit')} loading={action.isPending}>
                    <Send className="h-4 w-4" /> Submit for Approval
                  </Button>
                )}
                {po.status === 'PENDING_APPROVAL' && (
                  <>
                    <Button onClick={() => action.mutate('approve')} loading={action.isPending}>
                      <Check className="h-4 w-4" /> Approve
                    </Button>
                    <Button variant="danger" onClick={() => action.mutate('reject')} loading={action.isPending}>
                      <X className="h-4 w-4" /> Reject
                    </Button>
                  </>
                )}
              </div>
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

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-4">
              <Card className="p-4">
                <p className="text-xs font-semibold uppercase text-charcoal-muted">Subtotal</p>
                <p className="mt-1 text-lg font-bold text-charcoal">{po.currency} {Number(po.subtotalAmount).toFixed(2)}</p>
              </Card>
              <Card className="p-4">
                <p className="text-xs font-semibold uppercase text-charcoal-muted">Discount</p>
                <p className="mt-1 text-lg font-bold text-charcoal">{po.currency} {Number(po.discountAmount).toFixed(2)}</p>
              </Card>
              <Card className="p-4">
                <p className="text-xs font-semibold uppercase text-charcoal-muted">Tax</p>
                <p className="mt-1 text-lg font-bold text-charcoal">{po.currency} {Number(po.taxAmount).toFixed(2)}</p>
              </Card>
              <Card className="border-emerald-border bg-emerald-soft/40 p-4">
                <p className="text-xs font-semibold uppercase text-forest">Total</p>
                <p className="mt-1 text-lg font-bold text-forest">{po.currency} {Number(po.totalAmount).toFixed(2)}</p>
              </Card>
            </div>

            <Card className="overflow-x-auto">
              <div className="border-b border-canvas-border px-5 py-3">
                <h2 className="text-sm font-semibold text-charcoal">Line Items</h2>
              </div>
              <table className="w-full text-left text-sm">
                <thead className="bg-canvas text-xs uppercase text-charcoal-muted">
                  <tr>
                    <th className="px-4 py-2.5">Product</th>
                    <th className="px-4 py-2.5">Ordered</th>
                    <th className="px-4 py-2.5">Received</th>
                    <th className="px-4 py-2.5">Outstanding</th>
                    <th className="px-4 py-2.5">Unit Price</th>
                    <th className="px-4 py-2.5 text-right">Line Total</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-canvas-border">
                  {po.items.map((item) => (
                    <tr key={item.id}>
                      <td className="px-4 py-3 font-medium text-charcoal">
                        {item.productNameSnapshot || item.productId}
                        {item.productSkuSnapshot && <span className="ml-2 text-xs text-charcoal-muted">({item.productSkuSnapshot})</span>}
                      </td>
                      <td className="px-4 py-3">{item.orderedQuantity} {item.unitOfMeasure}</td>
                      <td className="px-4 py-3 text-emerald font-medium">{item.receivedQuantity}</td>
                      <td className="px-4 py-3 text-warn-text font-medium">{item.outstandingQuantity}</td>
                      <td className="px-4 py-3">{po.currency} {Number(item.unitPrice).toFixed(2)}</td>
                      <td className="px-4 py-3 text-right font-semibold">{po.currency} {Number(item.lineTotal).toFixed(2)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>

            <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
              <Card className="p-5">
                <h2 className="flex items-center gap-2 text-sm font-semibold text-charcoal">
                  <Clock className="h-4 w-4 text-forest" /> Lifecycle Timeline
                </h2>
                <ol className="mt-4 space-y-3 border-l-2 border-emerald-border pl-4">
                  {po.statusHistory.length === 0 ? (
                    <p className="text-xs text-charcoal-muted">No lifecycle transitions recorded yet.</p>
                  ) : (
                    po.statusHistory.map((h) => (
                      <li key={h.id} className="relative text-xs">
                        <span className="absolute -left-[21px] top-1 h-2.5 w-2.5 rounded-full bg-emerald" />
                        <p className="font-semibold text-charcoal">
                          {h.fromStatus ? `${h.fromStatus} → ${h.toStatus}` : h.toStatus}
                        </p>
                        {h.reason && <p className="text-charcoal-secondary">{h.reason}</p>}
                        <p className="text-charcoal-muted">
                          {new Date(h.changedAt).toLocaleString()} · Actor: {h.changedBy || 'system'}
                        </p>
                      </li>
                    ))
                  )}
                </ol>
              </Card>

              <Card className="p-5">
                <h2 className="text-sm font-semibold text-charcoal">Approval History</h2>
                <div className="mt-4 space-y-2">
                  {po.approvals.length === 0 ? (
                    <p className="text-xs text-charcoal-muted">No approval decisions recorded yet.</p>
                  ) : (
                    po.approvals.map((a) => (
                      <div key={a.id} className="rounded-lg border border-canvas-border bg-canvas/50 p-3 text-xs">
                        <div className="flex items-center justify-between">
                          <span className="font-semibold text-charcoal">#{a.approvalSequence} · {a.approverId}</span>
                          <Badge tone={a.decision === 'APPROVED' ? 'emerald' : a.decision === 'REJECTED' ? 'danger' : 'warning'}>
                            {a.decision}
                          </Badge>
                        </div>
                        {a.comments && <p className="mt-1 text-charcoal-secondary">{a.comments}</p>}
                        <p className="mt-1 text-charcoal-muted">{new Date(a.decidedAt).toLocaleString()} · v{a.poVersion}</p>
                      </div>
                    ))
                  )}
                </div>
              </Card>
            </div>
          </>
        )}
      </div>
    </AppShell>
  );
}
