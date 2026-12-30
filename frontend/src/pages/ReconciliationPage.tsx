import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ShieldCheck } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardHeader, CardTitle } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { inventoryApi } from '../api/inventoryApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function ReconciliationPage() {
  const { hasRole, hasPermission } = useAuth();
  const qc = useQueryClient();
  const canReconcile = hasRole('ROLE_ADMIN') || hasPermission('INVENTORY_RECONCILE');
  const [scope, setScope] = useState('FULL');

  const query = useQuery({
    queryKey: ['inventory-reconciliations'],
    queryFn: () => inventoryApi.listReconciliations(),
  });

  const runMut = useMutation({
    mutationFn: () => inventoryApi.runReconciliation(scope),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['inventory-reconciliations'] }),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Reconciliation</h1>
            <p className="mt-1 text-sm text-charcoal-muted">Read-only ledger vs. balance projection audit. Never overwrites balances automatically.</p>
          </div>
          {canReconcile && (
            <div className="flex items-center gap-2">
              <select value={scope} onChange={(e) => setScope(e.target.value)} className="rounded-lg border border-canvas-border bg-white px-3 py-2 text-xs">
                <option value="FULL">Full Scope</option>
                <option value="WAREHOUSE">Warehouse</option>
                <option value="PRODUCT">Product</option>
              </select>
              <Button variant="primary" loading={runMut.isPending} onClick={() => runMut.mutate()}>
                <ShieldCheck className="h-4 w-4" /> Run Audit
              </Button>
            </div>
          )}
        </div>

        {(query.isError || runMut.isError) && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{extractApiError(query.error ?? runMut.error).message}</span>
          </div>
        )}

        <Card>
          <CardHeader><CardTitle>Audit Runs</CardTitle></CardHeader>
          {!query.data || query.data.content.length === 0 ? (
            <div className="p-6"><EmptyState icon={ShieldCheck} title="No reconciliation audits yet" description="Run an audit to compare authoritative ledger sums against balance projections." /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                    <th className="px-5 py-3">Run ID</th>
                    <th className="px-5 py-3">Scope</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3 text-right">Mismatches</th>
                    <th className="px-5 py-3">Completed</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-canvas-border">
                  {query.data.content.map((r) => (
                    <tr key={r.id}>
                      <td className="px-5 py-3 font-mono text-xs">{r.id}</td>
                      <td className="px-5 py-3 text-xs">{r.scope}</td>
                      <td className="px-5 py-3"><Badge tone={r.mismatchCount === 0 ? 'emerald' : 'danger'}>{r.status}</Badge></td>
                      <td className="px-5 py-3 text-right font-mono text-xs font-semibold">{r.mismatchCount}</td>
                      <td className="px-5 py-3 text-xs text-charcoal-muted">{r.completedAt ? new Date(r.completedAt).toLocaleString() : '—'}</td>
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
