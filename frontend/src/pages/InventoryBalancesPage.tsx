import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowDownCircle, ArrowUpCircle, Boxes, ChevronLeft, ChevronRight, SlidersHorizontal } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { inventoryApi } from '../api/inventoryApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function InventoryBalancesPage() {
  const { hasRole, hasPermission } = useAuth();
  const qc = useQueryClient();

  const canReceive = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_RECEIVE');
  const canIssue = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_ISSUE');
  const canAdjust = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_ADJUST');

  const [productId, setProductId] = useState('');
  const [warehouseId, setWarehouseId] = useState('');
  const [page, setPage] = useState(0);
  const [opMode, setOpMode] = useState<'NONE' | 'RECEIVE' | 'ISSUE' | 'ADJUST'>('NONE');
  const [form, setForm] = useState({ productId: '', warehouseId: '', binId: '', qty: '', uom: 'EACH', reasonCode: 'MANUAL' });
  const [error, setError] = useState<string | null>(null);

  const query = useQuery({
    queryKey: ['inventory-balances', { productId, warehouseId, page }],
    queryFn: () => inventoryApi.listBalances({
      productId: productId || undefined,
      warehouseId: warehouseId || undefined,
      page,
      size: 10,
    }),
  });

  const submitMutation = useMutation({
    mutationFn: () => {
      const qty = Number(form.qty);
      if (opMode === 'RECEIVE') {
        return inventoryApi.receive({
          productId: form.productId, warehouseId: form.warehouseId, binId: form.binId,
          quantity: qty, unitOfMeasure: form.uom.toUpperCase(), reasonCode: form.reasonCode,
        });
      }
      if (opMode === 'ISSUE') {
        return inventoryApi.issue({
          productId: form.productId, warehouseId: form.warehouseId, binId: form.binId,
          quantity: qty, unitOfMeasure: form.uom.toUpperCase(), reasonCode: form.reasonCode,
        });
      }
      return inventoryApi.adjust({
        productId: form.productId, warehouseId: form.warehouseId, binId: form.binId,
        quantityDelta: qty, unitOfMeasure: form.uom.toUpperCase(), reasonCode: form.reasonCode,
      });
    },
    onSuccess: () => {
      setError(null);
      setOpMode('NONE');
      setForm({ productId: '', warehouseId: '', binId: '', qty: '', uom: 'EACH', reasonCode: 'MANUAL' });
      qc.invalidateQueries({ queryKey: ['inventory-balances'] });
      qc.invalidateQueries({ queryKey: ['inventory-ledger'] });
    },
    onError: (err) => setError(extractApiError(err).message),
  });

  const data = query.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Inventory Balances</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Authoritative on-hand, reserved, and available stock projections per product and bin.
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            {canReceive && (
              <Button variant="primary" onClick={() => setOpMode('RECEIVE')}>
                <ArrowDownCircle className="h-4 w-4" /> Receive Stock
              </Button>
            )}
            {canIssue && (
              <Button variant="secondary" onClick={() => setOpMode('ISSUE')}>
                <ArrowUpCircle className="h-4 w-4" /> Issue Stock
              </Button>
            )}
            {canAdjust && (
              <Button variant="forest" onClick={() => setOpMode('ADJUST')}>
                <SlidersHorizontal className="h-4 w-4" /> Adjust
              </Button>
            )}
          </div>
        </div>

        {(error || query.isError) && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{error ?? extractApiError(query.error).message}</span>
          </div>
        )}

        {opMode !== 'NONE' && (
          <Card>
            <CardHeader>
              <CardTitle>
                {opMode === 'RECEIVE' ? 'Post Stock Receipt' : opMode === 'ISSUE' ? 'Issue Available Stock' : 'Authorized Stock Adjustment'}
              </CardTitle>
              <Button variant="ghost" onClick={() => setOpMode('NONE')} className="px-2 py-1 text-xs">Cancel</Button>
            </CardHeader>
            <CardContent className="grid grid-cols-1 gap-3 sm:grid-cols-6">
              <input value={form.productId} onChange={(e) => setForm({ ...form, productId: e.target.value })} placeholder="Product ID" className="rounded-lg border border-canvas-border px-3 py-2 font-mono text-xs" />
              <input value={form.warehouseId} onChange={(e) => setForm({ ...form, warehouseId: e.target.value })} placeholder="Warehouse ID" className="rounded-lg border border-canvas-border px-3 py-2 font-mono text-xs" />
              <input value={form.binId} onChange={(e) => setForm({ ...form, binId: e.target.value })} placeholder="Bin ID" className="rounded-lg border border-canvas-border px-3 py-2 font-mono text-xs" />
              <input type="number" step="0.0001" value={form.qty} onChange={(e) => setForm({ ...form, qty: e.target.value })} placeholder={opMode === 'ADJUST' ? 'Delta (+/-)' : 'Quantity'} className="rounded-lg border border-canvas-border px-3 py-2 text-xs" />
              <input value={form.uom} onChange={(e) => setForm({ ...form, uom: e.target.value.toUpperCase() })} placeholder="EACH" className="rounded-lg border border-canvas-border px-3 py-2 text-xs uppercase" />
              <Button variant="primary" loading={submitMutation.isPending} onClick={() => submitMutation.mutate()} className="text-xs">
                Submit
              </Button>
            </CardContent>
          </Card>
        )}

        <Card className="p-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <input value={productId} onChange={(e) => { setProductId(e.target.value); setPage(0); }} placeholder="Filter by Product ID…" aria-label="Filter by product ID" className="rounded-lg border border-canvas-border px-3 py-2 font-mono text-sm" />
            <input value={warehouseId} onChange={(e) => { setWarehouseId(e.target.value); setPage(0); }} placeholder="Filter by Warehouse ID…" aria-label="Filter by warehouse ID" className="rounded-lg border border-canvas-border px-3 py-2 font-mono text-sm" />
          </div>
        </Card>

        <Card className="overflow-hidden">
          {query.isLoading ? (
            <p className="py-16 text-center text-sm text-charcoal-muted">Loading inventory balances…</p>
          ) : !data || data.content.length === 0 ? (
            <div className="p-6">
              <EmptyState icon={Boxes} title="No stock balances found" description="Post an opening balance or stock receipt to initialize inventory." />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full min-w-[780px] border-collapse text-left text-sm">
                  <thead>
                    <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                      <th className="px-5 py-3">Product ID</th>
                      <th className="px-5 py-3">Warehouse / Bin</th>
                      <th className="px-5 py-3 text-right">On Hand</th>
                      <th className="px-5 py-3 text-right">Reserved</th>
                      <th className="px-5 py-3 text-right">Available</th>
                      <th className="px-5 py-3">UoM</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-canvas-border">
                    {data.content.map((b) => (
                      <tr key={b.id} className="hover:bg-canvas/70">
                        <td className="px-5 py-3.5 font-mono text-xs font-semibold text-charcoal">{b.productId}</td>
                        <td className="px-5 py-3.5 font-mono text-xs text-charcoal-secondary">
                          <div>{b.warehouseId}</div>
                          <div className="text-charcoal-muted">{b.binId}</div>
                        </td>
                        <td className="px-5 py-3.5 text-right font-mono text-xs font-semibold text-charcoal">{b.onHandQuantity}</td>
                        <td className="px-5 py-3.5 text-right font-mono text-xs text-accentOrange-text">{b.reservedQuantity}</td>
                        <td className="px-5 py-3.5 text-right font-mono text-xs font-semibold text-forest">{b.availableQuantity}</td>
                        <td className="px-5 py-3.5"><Badge tone="forest">{b.unitOfMeasure}</Badge></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="flex items-center justify-between border-t border-canvas-border bg-canvas px-5 py-3 text-xs text-charcoal-muted">
                <span>Page {data.page + 1} of {Math.max(1, data.totalPages)} ({data.totalElements} records)</span>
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
