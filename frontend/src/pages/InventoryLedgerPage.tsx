import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Activity, AlertCircle, ChevronLeft, ChevronRight } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { inventoryApi } from '../api/inventoryApi';
import { extractApiError } from '../api/client';

export function InventoryLedgerPage() {
  const [productId, setProductId] = useState('');
  const [page, setPage] = useState(0);

  const query = useQuery({
    queryKey: ['inventory-ledger', { productId, page }],
    queryFn: () => inventoryApi.listLedger({ productId: productId || undefined, page, size: 15 }),
  });

  const data = query.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Stock Ledger</h1>
          <p className="mt-1 text-sm text-charcoal-muted">Immutable, append-only audit log of every stock and reservation movement.</p>
        </div>

        <Card className="p-4">
          <input value={productId} onChange={(e) => { setProductId(e.target.value); setPage(0); }} placeholder="Filter ledger by Product ID…" className="w-full max-w-md rounded-lg border border-canvas-border px-3 py-2 font-mono text-sm" />
        </Card>

        {query.isError && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{extractApiError(query.error).message}</span>
          </div>
        )}

        <Card className="overflow-hidden">
          {query.isLoading ? (
            <p className="py-16 text-center text-sm text-charcoal-muted">Loading ledger…</p>
          ) : !data || data.content.length === 0 ? (
            <div className="p-6"><EmptyState icon={Activity} title="No ledger movements" description="Every receipt, issue, adjustment, reservation, and transfer writes an immutable entry here." /></div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full min-w-[820px] border-collapse text-left text-sm">
                  <thead>
                    <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                      <th className="px-4 py-3">Timestamp</th>
                      <th className="px-4 py-3">Type</th>
                      <th className="px-4 py-3">Product / Bin</th>
                      <th className="px-4 py-3 text-right">Delta</th>
                      <th className="px-4 py-3 text-right">Before → After</th>
                      <th className="px-4 py-3">Actor</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-canvas-border">
                    {data.content.map((e) => (
                      <tr key={e.id} className="hover:bg-canvas/60">
                        <td className="px-4 py-3 text-xs text-charcoal-muted">{new Date(e.occurredAt).toLocaleString()}</td>
                        <td className="px-4 py-3"><Badge tone={e.quantityDelta >= 0 ? 'emerald' : 'orange'}>{e.movementType}</Badge></td>
                        <td className="px-4 py-3 font-mono text-xs text-charcoal">
                          <div>{e.productId}</div>
                          <div className="text-charcoal-muted">{e.binId}</div>
                        </td>
                        <td className={`px-4 py-3 text-right font-mono text-xs font-semibold ${e.quantityDelta >= 0 ? 'text-forest' : 'text-danger'}`}>
                          {e.quantityDelta > 0 ? `+${e.quantityDelta}` : e.quantityDelta} {e.unitOfMeasure}
                        </td>
                        <td className="px-4 py-3 text-right font-mono text-xs text-charcoal-secondary">{e.quantityBefore} → {e.quantityAfter}</td>
                        <td className="px-4 py-3 font-mono text-xs text-charcoal-muted">{e.actorId ?? 'system'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="flex items-center justify-between border-t border-canvas-border bg-canvas px-5 py-3 text-xs text-charcoal-muted">
                <span>Page {data.page + 1} of {Math.max(1, data.totalPages)} ({data.totalElements} movements)</span>
                <div className="flex gap-2">
                  <Button variant="secondary" disabled={data.first} onClick={() => setPage((p) => Math.max(0, p - 1))} className="px-3 py-1.5 text-xs"><ChevronLeft className="h-4 w-4" /> Prev</Button>
                  <Button variant="secondary" disabled={data.last} onClick={() => setPage((p) => p + 1)} className="px-3 py-1.5 text-xs">Next <ChevronRight className="h-4 w-4" /></Button>
                </div>
              </div>
            </>
          )}
        </Card>
      </div>
    </AppShell>
  );
}
