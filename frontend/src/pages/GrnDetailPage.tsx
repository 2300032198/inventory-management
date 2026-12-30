import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge } from '../components/ui/Badge';
import { procurementApi } from '../api/procurementApi';

export function GrnDetailPage() {
  const { id = '' } = useParams();
  const { data: grn, isLoading, isError } = useQuery({
    queryKey: ['grn', id],
    queryFn: () => procurementApi.getGrn(id),
    enabled: Boolean(id),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <Link to="/procurement/grns" className="inline-flex items-center gap-1.5 text-sm font-semibold text-forest hover:underline">
          <ArrowLeft className="h-4 w-4" /> Back to Goods Receiving
        </Link>

        {isLoading ? (
          <Card className="p-8 text-center text-sm text-charcoal-muted">Loading GRN...</Card>
        ) : isError || !grn ? (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">Unable to load GRN details.</Card>
        ) : (
          <>
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div>
                <div className="flex items-center gap-3">
                  <h1 className="text-2xl font-bold tracking-tight text-charcoal">{grn.grnNumber}</h1>
                  <Badge tone={grn.status === 'ACCEPTED' ? 'emerald' : grn.status === 'REJECTED' ? 'danger' : 'warning'}>
                    {grn.status}
                  </Badge>
                </div>
                <p className="mt-1 text-sm text-charcoal-muted">
                  PO: <Link to={`/procurement/purchase-orders/${grn.purchaseOrderId}`} className="font-semibold text-forest hover:underline">{grn.poNumber}</Link> · Warehouse: {grn.warehouseId}
                </p>
              </div>
            </div>

            <Card className="overflow-x-auto">
              <div className="border-b border-canvas-border px-5 py-3">
                <h2 className="text-sm font-semibold text-charcoal">Quantity Inspection Breakdown</h2>
              </div>
              <table className="w-full text-left text-sm">
                <thead className="bg-canvas text-xs uppercase text-charcoal-muted">
                  <tr>
                    <th className="px-4 py-2.5">Product</th>
                    <th className="px-4 py-2.5">Bin</th>
                    <th className="px-4 py-2.5">Received</th>
                    <th className="px-4 py-2.5">Accepted</th>
                    <th className="px-4 py-2.5">Rejected</th>
                    <th className="px-4 py-2.5">Damaged</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-canvas-border">
                  {grn.items.map((item) => (
                    <tr key={item.id}>
                      <td className="px-4 py-3 font-medium text-charcoal">{item.productId}</td>
                      <td className="px-4 py-3 text-charcoal-secondary">{item.destinationBinId}</td>
                      <td className="px-4 py-3 font-semibold">{item.receivedQuantity} {item.unitOfMeasure}</td>
                      <td className="px-4 py-3 font-semibold text-emerald">{item.acceptedQuantity}</td>
                      <td className="px-4 py-3 text-danger-text">{item.rejectedQuantity}</td>
                      <td className="px-4 py-3 text-warn-text">{item.damagedQuantity}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>

            <Card className="overflow-x-auto">
              <div className="border-b border-canvas-border px-5 py-3">
                <h2 className="text-sm font-semibold text-charcoal">InventoryService Receipt Sync Log</h2>
              </div>
              {grn.receipts.length === 0 ? (
                <p className="p-5 text-sm text-charcoal-muted">No inventory receipts have been queued yet.</p>
              ) : (
                <table className="w-full text-left text-sm">
                  <thead className="bg-canvas text-xs uppercase text-charcoal-muted">
                    <tr>
                      <th className="px-4 py-2.5">Idempotency Key</th>
                      <th className="px-4 py-2.5">Qty</th>
                      <th className="px-4 py-2.5">Status</th>
                      <th className="px-4 py-2.5">Attempts</th>
                      <th className="px-4 py-2.5">Balance / Error</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-canvas-border">
                    {grn.receipts.map((r) => (
                      <tr key={r.id}>
                        <td className="px-4 py-3 font-mono text-xs text-charcoal-secondary">{r.idempotencyKey}</td>
                        <td className="px-4 py-3">{r.acceptedQuantity} {r.unitOfMeasure}</td>
                        <td className="px-4 py-3">
                          <Badge tone={r.integrationStatus === 'SUCCEEDED' ? 'emerald' : r.integrationStatus === 'FAILED' ? 'danger' : 'warning'}>
                            {r.integrationStatus}
                          </Badge>
                        </td>
                        <td className="px-4 py-3">{r.attemptCount}</td>
                        <td className="px-4 py-3 text-xs text-charcoal-muted">{r.inventoryBalanceId || r.lastError || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </Card>
          </>
        )}
      </div>
    </AppShell>
  );
}
