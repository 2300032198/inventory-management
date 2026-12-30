import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { AlertCircle, ChevronLeft, ChevronRight, Edit3, Eye, GitFork, Plus, Search, Warehouse as WarehouseIcon } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { warehouseApi } from '../api/warehouseApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { WarehouseStatus } from '../types/warehouse';

const STATUS_TONE: Record<WarehouseStatus, BadgeTone> = {
  ACTIVE: 'emerald',
  UNDER_MAINTENANCE: 'warning',
  INACTIVE: 'neutral',
  CLOSED: 'danger',
};

export function WarehousesPage() {
  const { hasRole, hasPermission } = useAuth();
  const canCreate = hasRole('ROLE_ADMIN') || hasPermission('WAREHOUSES_CREATE');
  const canUpdate = hasRole('ROLE_ADMIN') || hasPermission('WAREHOUSES_UPDATE');

  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<WarehouseStatus | ''>('');
  const [country, setCountry] = useState('');
  const [page, setPage] = useState(0);

  const query = useQuery({
    queryKey: ['warehouses', { search, status, country, page }],
    queryFn: () => warehouseApi.list({ search, status, country, page, size: 10 }),
  });

  const data = query.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Warehouses</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Manage physical storage sites, configured capacity metadata, and location hierarchies.
            </p>
          </div>
          {canCreate && (
            <Link to="/warehouses/new">
              <Button variant="primary">
                <Plus className="h-4 w-4" aria-hidden="true" />
                Add Warehouse
              </Button>
            </Link>
          )}
        </div>

        <Card className="p-4">
          <div className="grid grid-cols-1 gap-3 md:grid-cols-12">
            <div className="relative md:col-span-6">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-charcoal-muted" />
              <input
                type="search"
                value={search}
                onChange={(e) => { setSearch(e.target.value); setPage(0); }}
                placeholder="Search by warehouse name, code, or city…"
                aria-label="Search warehouses"
                className="block w-full rounded-lg border border-canvas-border bg-white py-2 pl-9 pr-3 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              />
            </div>
            <div className="md:col-span-3">
              <select
                value={status}
                onChange={(e) => { setStatus(e.target.value as WarehouseStatus | ''); setPage(0); }}
                aria-label="Filter by status"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              >
                <option value="">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="UNDER_MAINTENANCE">Under Maintenance</option>
                <option value="INACTIVE">Inactive</option>
                <option value="CLOSED">Closed</option>
              </select>
            </div>
            <div className="md:col-span-3">
              <input
                type="text"
                maxLength={2}
                value={country}
                onChange={(e) => { setCountry(e.target.value.toUpperCase()); setPage(0); }}
                placeholder="Country (US)"
                aria-label="Filter by country"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              />
            </div>
          </div>
        </Card>

        {query.isError && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{extractApiError(query.error).message}</span>
          </div>
        )}

        <Card className="overflow-hidden">
          {query.isLoading ? (
            <div className="flex flex-col items-center gap-3 py-16 text-charcoal-muted">
              <div className="h-7 w-7 animate-spin rounded-full border-2 border-canvas-border border-t-emerald" />
              <p className="text-sm font-medium">Loading warehouses…</p>
            </div>
          ) : !data || data.content.length === 0 ? (
            <div className="p-6">
              <EmptyState icon={WarehouseIcon} title="No warehouses found" description="Create your first warehouse site to define zones, aisles, racks, shelves, and bins." />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full min-w-[780px] border-collapse text-left text-sm">
                  <thead>
                    <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                      <th className="px-5 py-3">Warehouse</th>
                      <th className="px-5 py-3">Code</th>
                      <th className="px-5 py-3">Location</th>
                      <th className="px-5 py-3">Type</th>
                      <th className="px-5 py-3">Configured Capacity</th>
                      <th className="px-5 py-3">Status</th>
                      <th className="px-5 py-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-canvas-border">
                    {data.content.map((w) => (
                      <tr key={w.id} className="hover:bg-canvas/70">
                        <td className="px-5 py-3.5">
                          <Link to={`/warehouses/${w.id}`} className="font-semibold text-charcoal hover:text-emerald">{w.name}</Link>
                          <p className="text-xs text-charcoal-muted">{w.timezone}</p>
                        </td>
                        <td className="px-5 py-3.5 font-mono text-xs text-charcoal">{w.warehouseCode}</td>
                        <td className="px-5 py-3.5 text-xs text-charcoal-secondary">{w.city}, {w.countryCode}</td>
                        <td className="px-5 py-3.5 text-xs text-charcoal">{w.warehouseType}</td>
                        <td className="px-5 py-3.5 text-xs text-charcoal-secondary">
                          {w.totalCapacity != null ? `${w.totalCapacity} ${w.capacityUnit ?? ''}` : '—'}
                        </td>
                        <td className="px-5 py-3.5"><Badge tone={STATUS_TONE[w.status]}>{w.status.replace('_', ' ')}</Badge></td>
                        <td className="px-5 py-3.5">
                          <div className="flex items-center justify-end gap-1.5">
                            <Link to={`/warehouses/${w.id}/hierarchy`} title="Manage hierarchy" className="rounded-lg border border-canvas-border p-1.5 text-forest hover:bg-forest-muted">
                              <GitFork className="h-4 w-4" />
                            </Link>
                            <Link to={`/warehouses/${w.id}`} title="View warehouse" className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-canvas">
                              <Eye className="h-4 w-4" />
                            </Link>
                            {canUpdate && (
                              <Link to={`/warehouses/${w.id}/edit`} title="Edit warehouse" className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-emerald-soft hover:text-forest">
                                <Edit3 className="h-4 w-4" />
                              </Link>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="flex flex-col items-center justify-between gap-3 border-t border-canvas-border bg-canvas px-5 py-3 sm:flex-row">
                <p className="text-xs text-charcoal-muted">
                  Page <span className="font-semibold text-charcoal">{data.page + 1}</span> of{' '}
                  <span className="font-semibold text-charcoal">{Math.max(1, data.totalPages)}</span> ({data.totalElements} total)
                </p>
                <div className="flex items-center gap-2">
                  <Button variant="secondary" disabled={data.first} onClick={() => setPage((p) => Math.max(0, p - 1))} className="px-3 py-1.5 text-xs">
                    <ChevronLeft className="h-4 w-4" /> Previous
                  </Button>
                  <Button variant="secondary" disabled={data.last} onClick={() => setPage((p) => p + 1)} className="px-3 py-1.5 text-xs">
                    Next <ChevronRight className="h-4 w-4" />
                  </Button>
                </div>
              </div>
            </>
          )}
        </Card>
      </div>
    </AppShell>
  );
}
