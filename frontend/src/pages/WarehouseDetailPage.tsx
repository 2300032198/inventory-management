import { Link, useNavigate, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { AlertCircle, ArrowLeft, Edit3, GitFork, Warehouse as WarehouseIcon } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card';
import { warehouseApi } from '../api/warehouseApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function WarehouseDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { hasRole, hasPermission } = useAuth();
  const canUpdate = hasRole('ROLE_ADMIN') || hasPermission('WAREHOUSES_UPDATE');

  const query = useQuery({
    queryKey: ['warehouse', id],
    queryFn: () => warehouseApi.getById(id!),
    enabled: Boolean(id),
  });

  const w = query.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-5xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-3">
            <Link to="/warehouses" className="rounded-lg border border-canvas-border bg-white p-2 text-charcoal-secondary hover:bg-canvas">
              <ArrowLeft className="h-4 w-4" />
            </Link>
            <div>
              <h1 className="text-2xl font-semibold tracking-tight text-charcoal">{w?.name ?? 'Warehouse Details'}</h1>
              {w && <p className="font-mono text-xs text-charcoal-muted">Code: {w.warehouseCode}</p>}
            </div>
          </div>
          {w && (
            <div className="flex items-center gap-2">
              <Button variant="forest" onClick={() => navigate(`/warehouses/${w.id}/hierarchy`)}>
                <GitFork className="h-4 w-4" /> Location Hierarchy
              </Button>
              {canUpdate && (
                <Button variant="secondary" onClick={() => navigate(`/warehouses/${w.id}/edit`)}>
                  <Edit3 className="h-4 w-4" /> Edit
                </Button>
              )}
            </div>
          )}
        </div>

        {query.isError && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{extractApiError(query.error).message}</span>
          </div>
        )}

        {query.isLoading || !w ? (
          <Card className="py-16 text-center text-sm text-charcoal-muted">Loading warehouse…</Card>
        ) : (
          <Card>
            <CardHeader>
              <div className="flex items-center gap-2">
                <WarehouseIcon className="h-4 w-4 text-forest" />
                <CardTitle>Site Metadata &amp; Configured Capacity</CardTitle>
              </div>
              <Badge tone={w.status === 'ACTIVE' ? 'emerald' : 'warning'}>{w.status.replace('_', ' ')}</Badge>
            </CardHeader>
            <CardContent className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {[
                { label: 'Address', value: `${w.addressLine1}, ${w.city}, ${w.countryCode}` },
                { label: 'Type', value: w.warehouseType },
                { label: 'Timezone', value: w.timezone },
                { label: 'Configured Capacity', value: w.totalCapacity != null ? `${w.totalCapacity} ${w.capacityUnit ?? ''}` : 'Not configured' },
                { label: 'Occupied Capacity', value: 'Pending InventoryService' },
                { label: 'Contact', value: w.contactName || w.contactEmail || '—' },
              ].map((item) => (
                <div key={item.label} className="rounded-lg border border-canvas-border bg-canvas p-3.5">
                  <p className="text-[11px] font-medium uppercase tracking-wider text-charcoal-muted">{item.label}</p>
                  <p className="mt-1 text-sm font-semibold text-charcoal">{item.value}</p>
                </div>
              ))}
            </CardContent>
          </Card>
        )}
      </div>
    </AppShell>
  );
}
