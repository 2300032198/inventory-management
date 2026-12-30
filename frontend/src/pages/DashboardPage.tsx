import {
  Activity,
  AlertTriangle,
  BarChart3,
  Boxes,
  CheckCircle2,
  ClipboardList,
  Clock,
  Package,
  PieChart,
  Shield,
  Truck,
  Warehouse,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { useAuth } from '../context/AuthContext';

const KPI_PLACEHOLDERS = [
  { label: 'Active SKUs', icon: Package, toneClass: 'bg-forest-muted text-forest', note: 'Pending product-service (M2)' },
  { label: 'Total Units On Hand', icon: Boxes, toneClass: 'bg-emerald-soft text-emerald', note: 'Pending inventory-service' },
  { label: 'Low Stock Alerts', icon: AlertTriangle, toneClass: 'bg-warn-soft text-warn-text', note: 'Pending inventory-service' },
  { label: 'Open Purchase Orders', icon: ClipboardList, toneClass: 'bg-accentOrange-soft text-accentOrange-text', note: 'Pending purchase-order-service' },
];

const PLANNED_MODULES = [
  {
    title: 'Product & Category Catalog',
    service: 'product-service',
    milestone: 'M2 Next',
    tone: 'emerald' as const,
    icon: Package,
    description: 'SKU master data, category hierarchy, barcodes, and units of measure.',
  },
  {
    title: 'Supplier Management',
    service: 'supplier-service',
    milestone: 'Planned',
    tone: 'orange' as const,
    icon: Truck,
    description: 'Supplier directory, lead times, contacts, and SLA performance.',
  },
  {
    title: 'Warehouse Operations',
    service: 'warehouse-service',
    milestone: 'Planned',
    tone: 'forest' as const,
    icon: Warehouse,
    description: 'Sites, zones, aisles, racks, bins, and storage capacity tracking.',
  },
  {
    title: 'Inventory Balances',
    service: 'inventory-service',
    milestone: 'Planned',
    tone: 'neutral' as const,
    icon: Boxes,
    description: 'Real-time stock levels, reservations, adjustments, and Kafka events.',
  },
];

export function DashboardPage() {
  const { user } = useAuth();

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        {/* Welcome Banner (real authenticated data) */}
        <Card className="overflow-hidden border-forest/15">
          <div className="h-1 w-full bg-forest" aria-hidden="true" />
          <div className="flex flex-col gap-5 p-6 lg:flex-row lg:items-center lg:justify-between">
            <div className="space-y-1.5">
              <div className="flex flex-wrap items-center gap-2">
                <Badge tone="emerald">
                  <CheckCircle2 className="h-3 w-3" aria-hidden="true" />
                  Authenticated Session
                </Badge>
                <Badge tone="forest">Milestone M1</Badge>
              </div>
              <h1 className="text-2xl font-semibold tracking-tight text-charcoal">
                Welcome back, {user?.firstName}
              </h1>
              <p className="text-sm text-charcoal-muted">
                Signed in as <span className="font-medium text-charcoal">{user?.email}</span> via
                Spring Cloud API Gateway &amp; AuthService.
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3 sm:flex sm:flex-wrap sm:items-center">
              <div className="rounded-lg border border-canvas-border bg-canvas px-4 py-2.5">
                <p className="text-[11px] font-medium text-charcoal-muted">Account Status</p>
                <p className="mt-0.5 text-sm font-semibold text-forest">{user?.status}</p>
              </div>
              <div className="rounded-lg border border-canvas-border bg-canvas px-4 py-2.5">
                <p className="text-[11px] font-medium text-charcoal-muted">Permissions</p>
                <p className="mt-0.5 text-sm font-semibold text-charcoal">
                  {user?.permissions.length ?? 0} granted
                </p>
              </div>
              <div className="col-span-2 flex flex-wrap gap-1.5 sm:col-auto sm:max-w-xs sm:justify-end">
                {user?.roles.map((role) => (
                  <Badge key={role} tone="forest">
                    <Shield className="h-3 w-3" aria-hidden="true" />
                    {role}
                  </Badge>
                ))}
              </div>
            </div>
          </div>
        </Card>

        {/* Summary KPI Cards (honest placeholders until M2+) */}
        <section aria-labelledby="kpi-heading" className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 id="kpi-heading" className="text-sm font-semibold tracking-tight text-charcoal">
              Operational Overview
            </h2>
            <Badge tone="warning">Placeholder metrics · Live data starts in M2</Badge>
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {KPI_PLACEHOLDERS.map((kpi) => {
              const Icon = kpi.icon;
              return (
                <Card key={kpi.label} className="p-5">
                  <div className="flex items-start justify-between">
                    <p className="text-xs font-medium text-charcoal-muted">{kpi.label}</p>
                    <span className={`flex h-9 w-9 items-center justify-center rounded-lg ${kpi.toneClass}`}>
                      <Icon className="h-4 w-4" aria-hidden="true" />
                    </span>
                  </div>
                  <p className="mt-3 text-3xl font-semibold tracking-tight text-charcoal/35">—</p>
                  <p className="mt-1.5 text-[11px] text-charcoal-muted">{kpi.note}</p>
                </Card>
              );
            })}
          </div>
        </section>

        {/* Chart Containers */}
        <section className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <Card className="lg:col-span-8">
            <CardHeader>
              <div>
                <CardTitle>Stock Movement Trend</CardTitle>
                <CardDescription>Inbound receipts vs. outbound dispatches (30-day window)</CardDescription>
              </div>
              <Badge tone="neutral">Chart placeholder</Badge>
            </CardHeader>
            <CardContent>
              <EmptyState
                icon={BarChart3}
                title="No movement data connected"
                description="Time-series inventory charts will populate automatically once inventory-service publishes stock events over Kafka."
                badgeLabel="Awaiting M2+"
                badgeTone="neutral"
              />
            </CardContent>
          </Card>

          <Card className="lg:col-span-4">
            <CardHeader>
              <div>
                <CardTitle>Category Distribution</CardTitle>
                <CardDescription>Share of active SKUs by category</CardDescription>
              </div>
              <Badge tone="neutral">M2</Badge>
            </CardHeader>
            <CardContent>
              <EmptyState
                icon={PieChart}
                title="Catalog not yet active"
                description="Connects to product-service in Milestone M2."
                badgeLabel="Planned · M2"
                badgeTone="emerald"
              />
            </CardContent>
          </Card>
        </section>

        {/* Alerts & Purchase Order Summary */}
        <section className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <div className="flex items-center gap-2">
                <span className="h-2 w-2 rounded-full bg-danger" aria-hidden="true" />
                <div>
                  <CardTitle>Low-Stock Alerts</CardTitle>
                  <CardDescription>Items approaching or below reorder threshold</CardDescription>
                </div>
              </div>
              <Badge tone="danger">0 Active</Badge>
            </CardHeader>
            <CardContent>
              <EmptyState
                icon={AlertTriangle}
                title="Alert monitoring not yet active"
                description="Critical and warning thresholds will appear here when inventory-service and notification-service come online."
                badgeLabel="No live alerts"
                badgeTone="warning"
              />
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div className="flex items-center gap-2">
                <span className="h-2 w-2 rounded-full bg-accentOrange" aria-hidden="true" />
                <div>
                  <CardTitle>Purchase Order Summary</CardTitle>
                  <CardDescription>Open, pending approval, and receiving status</CardDescription>
                </div>
              </div>
              <Badge tone="orange">Planned</Badge>
            </CardHeader>
            <CardContent className="space-y-3">
              {[
                { label: 'Draft / Pending Approval', tone: 'warning' as const },
                { label: 'Ordered / In Transit', tone: 'orange' as const },
                { label: 'Received This Month', tone: 'emerald' as const },
              ].map((row) => (
                <div
                  key={row.label}
                  className="flex items-center justify-between rounded-lg border border-canvas-border bg-canvas px-4 py-2.5"
                >
                  <span className="text-xs font-medium text-charcoal">{row.label}</span>
                  <Badge tone={row.tone}>—</Badge>
                </div>
              ))}
              <p className="pt-1 text-[11px] text-charcoal-muted">
                Placeholder summary · connects to <span className="font-mono">purchase-order-service</span>.
              </p>
            </CardContent>
          </Card>
        </section>

        {/* Recent Activity Table */}
        <Card>
          <CardHeader>
            <div>
              <CardTitle>Recent Activity</CardTitle>
              <CardDescription>Latest operational events across StockFlow services</CardDescription>
            </div>
            <Badge tone="neutral">
              <Clock className="h-3 w-3" aria-hidden="true" />
              Awaiting domain events
            </Badge>
          </CardHeader>
          <div className="overflow-x-auto">
            <table className="w-full min-w-[600px] border-collapse text-left text-sm">
              <thead>
                <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                  <th className="px-5 py-3">Timestamp</th>
                  <th className="px-5 py-3">Service</th>
                  <th className="px-5 py-3">Event</th>
                  <th className="px-5 py-3">Actor</th>
                  <th className="px-5 py-3">Status</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td colSpan={5} className="px-5 py-8 text-center">
                    <div className="inline-flex flex-col items-center gap-1.5">
                      <Activity className="h-5 w-5 text-charcoal-muted" aria-hidden="true" />
                      <p className="text-sm font-medium text-charcoal">No operational events recorded yet</p>
                      <p className="text-xs text-charcoal-muted">
                        Product, inventory, and purchase-order activity will stream here starting in M2.
                      </p>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </Card>

        {/* Planned Modules Roadmap */}
        <section aria-labelledby="roadmap-heading" className="space-y-3">
          <h2 id="roadmap-heading" className="text-sm font-semibold tracking-tight text-charcoal">
            Microservices Roadmap
          </h2>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-4">
            {PLANNED_MODULES.map((mod) => {
              const Icon = mod.icon;
              return (
                <Card key={mod.title} className="flex flex-col p-5 transition-shadow hover:shadow-elevated">
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-forest-muted text-forest">
                      <Icon className="h-5 w-5" aria-hidden="true" />
                    </div>
                    <Badge tone={mod.tone}>{mod.milestone}</Badge>
                  </div>
                  <h3 className="mt-4 text-sm font-semibold text-charcoal">{mod.title}</h3>
                  <p className="mt-1 flex-1 text-xs leading-relaxed text-charcoal-muted">
                    {mod.description}
                  </p>
                  <p className="mt-3 border-t border-canvas-border pt-2.5 font-mono text-[11px] text-charcoal-secondary">
                    {mod.service}
                  </p>
                </Card>
              );
            })}
          </div>
        </section>
      </div>
    </AppShell>
  );
}
