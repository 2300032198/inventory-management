import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ChevronLeft, ChevronRight, Edit3, Eye, Plus, Search, Truck } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { supplierApi } from '../api/supplierApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { SupplierStatus } from '../types/supplier';

const STATUS_TONE: Record<SupplierStatus, BadgeTone> = {
  ACTIVE: 'emerald',
  UNDER_REVIEW: 'warning',
  SUSPENDED: 'danger',
  INACTIVE: 'neutral',
};

export function SuppliersPage() {
  const { hasRole, hasPermission } = useAuth();
  const queryClient = useQueryClient();

  const canCreate = hasRole('ROLE_ADMIN') || hasPermission('SUPPLIERS_CREATE');
  const canUpdate = hasRole('ROLE_ADMIN') || hasPermission('SUPPLIERS_UPDATE');
  const canManageStatus = hasRole('ROLE_ADMIN') || hasPermission('SUPPLIERS_MANAGE_STATUS');

  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<SupplierStatus | ''>('');
  const [country, setCountry] = useState('');
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc');
  const [page, setPage] = useState(0);
  const [actionError, setActionError] = useState<string | null>(null);

  const suppliersQuery = useQuery({
    queryKey: ['suppliers', { search, status, country, page, sortBy, sortDir }],
    queryFn: () => supplierApi.list({ search, status, country, page, size: 10, sortBy, sortDir }),
  });

  const statusMutation = useMutation({
    mutationFn: ({ id, nextStatus }: { id: string; nextStatus: SupplierStatus }) =>
      supplierApi.changeStatus(id, nextStatus),
    onSuccess: () => {
      setActionError(null);
      queryClient.invalidateQueries({ queryKey: ['suppliers'] });
    },
    onError: (err) => setActionError(extractApiError(err).message),
  });

  const data = suppliersQuery.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Suppliers</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Manage vendor profiles, contacts, addresses, and procurement eligibility.
            </p>
          </div>
          {canCreate && (
            <Link to="/suppliers/new">
              <Button variant="primary">
                <Plus className="h-4 w-4" aria-hidden="true" />
                Add Supplier
              </Button>
            </Link>
          )}
        </div>

        <Card className="p-4">
          <div className="grid grid-cols-1 gap-3 md:grid-cols-12">
            <div className="relative md:col-span-5">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-charcoal-muted"
                aria-hidden="true"
              />
              <input
                type="search"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
                placeholder="Search by supplier name, code, or email…"
                aria-label="Search suppliers"
                className="block w-full rounded-lg border border-canvas-border bg-white py-2 pl-9 pr-3 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              />
            </div>

            <div className="md:col-span-3">
              <select
                value={status}
                onChange={(e) => {
                  setStatus(e.target.value as SupplierStatus | '');
                  setPage(0);
                }}
                aria-label="Filter by status"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              >
                <option value="">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="UNDER_REVIEW">Under Review</option>
                <option value="SUSPENDED">Suspended</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>

            <div className="md:col-span-2">
              <input
                type="text"
                value={country}
                maxLength={2}
                onChange={(e) => {
                  setCountry(e.target.value.toUpperCase());
                  setPage(0);
                }}
                placeholder="Country (US)"
                aria-label="Filter by country"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              />
            </div>

            <div className="md:col-span-2">
              <select
                value={`${sortBy}:${sortDir}`}
                onChange={(e) => {
                  const [f, d] = e.target.value.split(':');
                  setSortBy(f);
                  setSortDir(d as 'asc' | 'desc');
                  setPage(0);
                }}
                aria-label="Sort suppliers"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              >
                <option value="createdAt:desc">Newest first</option>
                <option value="displayName:asc">Name (A–Z)</option>
                <option value="supplierCode:asc">Code (A–Z)</option>
                <option value="leadTimeDays:asc">Lead time</option>
              </select>
            </div>
          </div>
        </Card>

        {(suppliersQuery.isError || actionError) && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" aria-hidden="true" />
            <span>{actionError ?? extractApiError(suppliersQuery.error).message}</span>
          </div>
        )}

        <Card className="overflow-hidden">
          {suppliersQuery.isLoading ? (
            <div className="flex flex-col items-center gap-3 py-16 text-charcoal-muted">
              <div className="h-7 w-7 animate-spin rounded-full border-2 border-canvas-border border-t-emerald" />
              <p className="text-sm font-medium">Loading suppliers…</p>
            </div>
          ) : !data || data.content.length === 0 ? (
            <div className="p-6">
              <EmptyState
                icon={Truck}
                title="No suppliers found"
                description="Add your first supplier or adjust your search filters."
              />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full min-w-[780px] border-collapse text-left text-sm">
                  <thead>
                    <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                      <th className="px-5 py-3">Supplier</th>
                      <th className="px-5 py-3">Code</th>
                      <th className="px-5 py-3">Contact</th>
                      <th className="px-5 py-3">Country / Currency</th>
                      <th className="px-5 py-3">Lead Time</th>
                      <th className="px-5 py-3">Status</th>
                      <th className="px-5 py-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-canvas-border">
                    {data.content.map((s) => {
                      const primaryCountry = s.addresses.find((a) => a.primary)?.countryCode ?? s.addresses[0]?.countryCode ?? '—';
                      return (
                        <tr key={s.id} className="hover:bg-canvas/70">
                          <td className="px-5 py-3.5">
                            <Link to={`/suppliers/${s.id}`} className="font-semibold text-charcoal hover:text-emerald">
                              {s.displayName}
                            </Link>
                            <p className="text-xs text-charcoal-muted">{s.legalName}</p>
                          </td>
                          <td className="px-5 py-3.5 font-mono text-xs text-charcoal">{s.supplierCode}</td>
                          <td className="px-5 py-3.5 text-xs text-charcoal-secondary">
                            <div>{s.email}</div>
                            {s.phone && <div className="text-charcoal-muted">{s.phone}</div>}
                          </td>
                          <td className="px-5 py-3.5 text-xs text-charcoal">
                            {primaryCountry} · {s.currency}
                          </td>
                          <td className="px-5 py-3.5 text-xs text-charcoal-secondary">
                            {s.leadTimeDays != null ? `${s.leadTimeDays} days` : '—'}
                          </td>
                          <td className="px-5 py-3.5">
                            <Badge tone={STATUS_TONE[s.status]}>{s.status.replace('_', ' ')}</Badge>
                          </td>
                          <td className="px-5 py-3.5">
                            <div className="flex items-center justify-end gap-1.5">
                              <Link
                                to={`/suppliers/${s.id}`}
                                title="View supplier"
                                className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-canvas hover:text-charcoal"
                              >
                                <Eye className="h-4 w-4" />
                              </Link>
                              {canUpdate && (
                                <Link
                                  to={`/suppliers/${s.id}/edit`}
                                  title="Edit supplier"
                                  className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-emerald-soft hover:text-forest"
                                >
                                  <Edit3 className="h-4 w-4" />
                                </Link>
                              )}
                              {canManageStatus && s.status !== 'SUSPENDED' && (
                                <Button
                                  variant="secondary"
                                  className="px-2 py-1 text-[11px]"
                                  onClick={() => statusMutation.mutate({ id: s.id, nextStatus: 'SUSPENDED' })}
                                >
                                  Suspend
                                </Button>
                              )}
                            </div>
                          </td>
                        </tr>
                      );
                    })}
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
