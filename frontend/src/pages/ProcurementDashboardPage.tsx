import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { ClipboardList, CheckCircle2, PackageCheck, AlertTriangle, ArrowRight } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge } from '../components/ui/Badge';
import { procurementApi } from '../api/procurementApi';

export function ProcurementDashboardPage() {
  const { data: summary, isLoading, isError } = useQuery({
    queryKey: ['procurement-summary'],
    queryFn: procurementApi.getSummary,
  });

  const { data: analytics } = useQuery({
    queryKey: ['procurement-analytics'],
    queryFn: procurementApi.getAnalytics,
    retry: false,
  });

  const kpis = [
    { label: 'Total PO Value', value: analytics ? `$${Number(analytics.totalPurchaseOrderValue).toLocaleString()}` : '—', tone: 'forest' as const },
    { label: 'Open Commitment', value: analytics ? `$${Number(analytics.openCommitmentValue).toLocaleString()}` : '—', tone: 'emerald' as const },
    { label: 'Pending Approval', value: summary?.pendingApprovalPurchaseOrders ?? 0, tone: 'warning' as const },
    { label: 'Outstanding Qty', value: analytics ? Number(analytics.totalOutstandingQuantity).toLocaleString() : '—', tone: 'orange' as const },
    { label: 'Avg GRN Cycle (min)', value: analytics ? analytics.averageGrnProcessingMinutes : '—', tone: 'neutral' as const },
    { label: 'Failed Inventory Syncs', value: summary?.failedReceiptIntegrations ?? 0, tone: (summary?.failedReceiptIntegrations ?? 0) > 0 ? 'danger' as const : 'neutral' as const },
  ];

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-charcoal">Procurement Overview</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Server-aggregated purchase order value, approval backlog, GRN cycle time, and supplier spend distribution.
            </p>
          </div>
          <Badge tone="emerald">M6 Analytics</Badge>
        </div>

        {isError && (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">
            Unable to load procurement summary. Verify PurchaseOrderService is running and accessible via the gateway.
          </Card>
        )}

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {kpis.map((kpi) => (
            <Card key={kpi.label} className="p-5">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold uppercase tracking-wide text-charcoal-muted">{kpi.label}</p>
                <Badge tone={kpi.tone}>{isLoading ? '…' : kpi.value}</Badge>
              </div>
              <p className="mt-3 text-3xl font-bold text-charcoal">{isLoading ? '—' : kpi.value}</p>
            </Card>
          ))}
        </div>

        {analytics && analytics.topSuppliers.length > 0 && (
          <Card className="overflow-x-auto">
            <div className="border-b border-canvas-border px-5 py-3">
              <h2 className="text-sm font-semibold text-charcoal">Top Suppliers by Spend</h2>
            </div>
            <table className="w-full text-left text-sm">
              <thead className="bg-canvas text-xs uppercase text-charcoal-muted">
                <tr>
                  <th className="px-4 py-2.5">Supplier</th>
                  <th className="px-4 py-2.5">Orders</th>
                  <th className="px-4 py-2.5 text-right">Total Value</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-canvas-border">
                {analytics.topSuppliers.map((s) => (
                  <tr key={s.supplierId}>
                    <td className="px-4 py-3 font-medium text-charcoal">{s.supplierName}</td>
                    <td className="px-4 py-3 text-charcoal-secondary">{s.orderCount}</td>
                    <td className="px-4 py-3 text-right font-semibold text-forest">${Number(s.totalValue).toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </Card>
        )}

        <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
          <Link to="/procurement/purchase-orders" className="block">
            <Card className="h-full p-5 transition-shadow hover:shadow-elevated">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-emerald-soft text-forest">
                  <ClipboardList className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-sm font-semibold text-charcoal">Purchase Orders</h2>
                  <p className="text-xs text-charcoal-muted">Create, inspect timeline, approve, and track POs</p>
                </div>
              </div>
              <div className="mt-4 flex items-center gap-1 text-xs font-semibold text-emerald">
                Open workspace <ArrowRight className="h-3.5 w-3.5" />
              </div>
            </Card>
          </Link>

          <Link to="/procurement/approvals" className="block">
            <Card className="h-full p-5 transition-shadow hover:shadow-elevated">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-warn-soft text-warn-text">
                  <AlertTriangle className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-sm font-semibold text-charcoal">Approval Inbox</h2>
                  <p className="text-xs text-charcoal-muted">{summary?.pendingApprovalPurchaseOrders ?? 0} orders awaiting decision</p>
                </div>
              </div>
              <div className="mt-4 flex items-center gap-1 text-xs font-semibold text-emerald">
                Review queue <ArrowRight className="h-3.5 w-3.5" />
              </div>
            </Card>
          </Link>

          <Link to="/procurement/grns" className="block">
            <Card className="h-full p-5 transition-shadow hover:shadow-elevated">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-forest-muted text-forest">
                  <PackageCheck className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-sm font-semibold text-charcoal">Goods Receiving (GRN)</h2>
                  <p className="text-xs text-charcoal-muted">
                    {summary?.pendingReceiptIntegrations ?? 0} pending receipt syncs
                  </p>
                </div>
              </div>
              <div className="mt-4 flex items-center gap-1 text-xs font-semibold text-emerald">
                Open receiving <ArrowRight className="h-3.5 w-3.5" />
              </div>
            </Card>
          </Link>
        </div>

        <Card className="flex items-center gap-2 border-canvas-border bg-canvas/50 px-4 py-3 text-xs text-charcoal-muted">
          <CheckCircle2 className="h-4 w-4 text-emerald" />
          All metrics above are queried directly from PurchaseOrderService. Pending outbox events: {summary?.pendingOutboxEvents ?? 0}.
        </Card>
      </div>
    </AppShell>
  );
}
