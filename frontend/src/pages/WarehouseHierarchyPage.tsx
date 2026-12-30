import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowLeft, Check, Copy, GitFork, Plus } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { warehouseApi } from '../api/warehouseApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { BinType, ZoneType } from '../types/warehouse';

export function WarehouseHierarchyPage() {
  const { id } = useParams<{ id: string }>();
  const queryClient = useQueryClient();
  const { hasRole, hasPermission } = useAuth();
  const canCreate = hasRole('ROLE_ADMIN') || hasPermission('LOCATIONS_CREATE');

  const [zoneForm, setZoneForm] = useState({ zoneCode: '', name: '', zoneType: 'STORAGE' as ZoneType });
  const [aisleForm, setAisleForm] = useState({ zoneId: '', aisleCode: '', name: '' });
  const [rackForm, setRackForm] = useState({ aisleId: '', rackCode: '', name: '' });
  const [shelfForm, setShelfForm] = useState({ rackId: '', shelfCode: '', name: '' });
  const [binForm, setBinForm] = useState({ shelfId: '', binCode: '', name: '', barcode: '', binType: 'STANDARD' as BinType });
  const [copiedPath, setCopiedPath] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const hierarchyQuery = useQuery({
    queryKey: ['warehouse-hierarchy', id],
    queryFn: () => warehouseApi.getHierarchy(id!),
    enabled: Boolean(id),
  });

  const invalidate = () => {
    setError(null);
    queryClient.invalidateQueries({ queryKey: ['warehouse-hierarchy', id] });
  };

  const addZone = useMutation({
    mutationFn: () => warehouseApi.createZone(id!, zoneForm),
    onSuccess: () => { setZoneForm({ zoneCode: '', name: '', zoneType: 'STORAGE' }); invalidate(); },
    onError: (err) => setError(extractApiError(err).message),
  });

  const addAisle = useMutation({
    mutationFn: () => warehouseApi.createAisle(id!, aisleForm.zoneId, { aisleCode: aisleForm.aisleCode, name: aisleForm.name }),
    onSuccess: () => { setAisleForm({ zoneId: '', aisleCode: '', name: '' }); invalidate(); },
    onError: (err) => setError(extractApiError(err).message),
  });

  const addRack = useMutation({
    mutationFn: () => warehouseApi.createRack(id!, rackForm.aisleId, { rackCode: rackForm.rackCode, name: rackForm.name }),
    onSuccess: () => { setRackForm({ aisleId: '', rackCode: '', name: '' }); invalidate(); },
    onError: (err) => setError(extractApiError(err).message),
  });

  const addShelf = useMutation({
    mutationFn: () => warehouseApi.createShelf(id!, shelfForm.rackId, { shelfCode: shelfForm.shelfCode, name: shelfForm.name }),
    onSuccess: () => { setShelfForm({ rackId: '', shelfCode: '', name: '' }); invalidate(); },
    onError: (err) => setError(extractApiError(err).message),
  });

  const addBin = useMutation({
    mutationFn: () =>
      warehouseApi.createBin(id!, binForm.shelfId, {
        binCode: binForm.binCode,
        name: binForm.name,
        barcode: binForm.barcode || undefined,
        binType: binForm.binType,
      }),
    onSuccess: () => { setBinForm({ shelfId: '', binCode: '', name: '', barcode: '', binType: 'STANDARD' }); invalidate(); },
    onError: (err) => setError(extractApiError(err).message),
  });

  const copyPath = (path: string) => {
    navigator.clipboard?.writeText(path);
    setCopiedPath(path);
    setTimeout(() => setCopiedPath(null), 1500);
  };

  const data = hierarchyQuery.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div className="flex items-center gap-3">
          <Link to={`/warehouses/${id}`} className="rounded-lg border border-canvas-border bg-white p-2 text-charcoal-secondary hover:bg-canvas">
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">
              {data ? `${data.warehouse.name} — Hierarchy` : 'Location Hierarchy'}
            </h1>
            <p className="text-sm text-charcoal-muted">
              Warehouse → Zone → Aisle → Rack → Shelf → Bin (configured locations only; no live stock quantities).
            </p>
          </div>
        </div>

        {(error || hierarchyQuery.isError) && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{error ?? extractApiError(hierarchyQuery.error).message}</span>
          </div>
        )}

        {canCreate && (
          <Card>
            <CardHeader>
              <div>
                <CardTitle>Add Zone</CardTitle>
                <CardDescription>Start building the warehouse layout from top-level zones.</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="grid grid-cols-1 gap-2 sm:grid-cols-4">
              <input value={zoneForm.zoneCode} onChange={(e) => setZoneForm({ ...zoneForm, zoneCode: e.target.value })} placeholder="Zone code (Z01)" className="rounded-lg border border-canvas-border px-3 py-2 font-mono text-xs uppercase" />
              <input value={zoneForm.name} onChange={(e) => setZoneForm({ ...zoneForm, name: e.target.value })} placeholder="Zone name" className="rounded-lg border border-canvas-border px-3 py-2 text-xs" />
              <select value={zoneForm.zoneType} onChange={(e) => setZoneForm({ ...zoneForm, zoneType: e.target.value as ZoneType })} className="rounded-lg border border-canvas-border bg-white px-3 py-2 text-xs">
                {['RECEIVING', 'STORAGE', 'PICKING', 'PACKING', 'SHIPPING', 'RETURNS', 'QUARANTINE', 'COLD_STORAGE'].map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
              <Button variant="primary" className="px-3 py-2 text-xs" onClick={() => addZone.mutate()} loading={addZone.isPending}>
                <Plus className="h-3.5 w-3.5" /> Add Zone
              </Button>
            </CardContent>
          </Card>
        )}

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <GitFork className="h-4 w-4 text-forest" />
              <CardTitle>Storage Tree</CardTitle>
            </div>
            <Badge tone="forest">{data?.zones.length ?? 0} zones</Badge>
          </CardHeader>
          <CardContent>
            {hierarchyQuery.isLoading ? (
              <p className="py-12 text-center text-sm text-charcoal-muted">Loading hierarchy…</p>
            ) : !data || data.zones.length === 0 ? (
              <EmptyState icon={GitFork} title="No zones configured" description="Add a zone above to begin mapping aisles, racks, shelves, and bins." />
            ) : (
              <div className="space-y-4">
                {data.zones.map((zone) => (
                  <div key={zone.id} className="rounded-lg border border-canvas-border bg-canvas p-4 space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <Badge tone="forest">{zone.zoneCode}</Badge>
                        <span className="text-sm font-semibold text-charcoal">{zone.name}</span>
                        <Badge tone="neutral">{zone.zoneType}</Badge>
                      </div>
                      {canCreate && (
                        <Button variant="secondary" className="px-2.5 py-1 text-[11px]" onClick={() => setAisleForm({ ...aisleForm, zoneId: zone.id })}>
                          + Aisle
                        </Button>
                      )}
                    </div>

                    {aisleForm.zoneId === zone.id && (
                      <div className="flex flex-wrap gap-2 pl-4">
                        <input value={aisleForm.aisleCode} onChange={(e) => setAisleForm({ ...aisleForm, aisleCode: e.target.value })} placeholder="A01" className="rounded border border-canvas-border bg-white px-2.5 py-1 font-mono text-xs uppercase" />
                        <input value={aisleForm.name} onChange={(e) => setAisleForm({ ...aisleForm, name: e.target.value })} placeholder="Aisle name" className="rounded border border-canvas-border bg-white px-2.5 py-1 text-xs" />
                        <Button variant="primary" className="px-2.5 py-1 text-xs" onClick={() => addAisle.mutate()}>Save</Button>
                      </div>
                    )}

                    <div className="space-y-2 pl-4">
                      {zone.aisles.map((aisle) => (
                        <div key={aisle.id} className="rounded-lg border border-canvas-border bg-white p-3 space-y-2">
                          <div className="flex items-center justify-between">
                            <div className="flex items-center gap-2">
                              <Badge tone="emerald">{aisle.aisleCode}</Badge>
                              <span className="text-xs font-semibold text-charcoal">{aisle.name}</span>
                            </div>
                            {canCreate && (
                              <Button variant="secondary" className="px-2 py-0.5 text-[11px]" onClick={() => setRackForm({ ...rackForm, aisleId: aisle.id })}>
                                + Rack
                              </Button>
                            )}
                          </div>

                          {rackForm.aisleId === aisle.id && (
                            <div className="flex flex-wrap gap-2 pl-4">
                              <input value={rackForm.rackCode} onChange={(e) => setRackForm({ ...rackForm, rackCode: e.target.value })} placeholder="R01" className="rounded border border-canvas-border px-2.5 py-1 font-mono text-xs uppercase" />
                              <input value={rackForm.name} onChange={(e) => setRackForm({ ...rackForm, name: e.target.value })} placeholder="Rack name" className="rounded border border-canvas-border px-2.5 py-1 text-xs" />
                              <Button variant="primary" className="px-2.5 py-1 text-xs" onClick={() => addRack.mutate()}>Save</Button>
                            </div>
                          )}

                          <div className="space-y-2 pl-4">
                            {aisle.racks.map((rack) => (
                              <div key={rack.id} className="rounded border border-canvas-border bg-canvas/60 p-2.5 space-y-2">
                                <div className="flex items-center justify-between">
                                  <span className="text-xs font-semibold text-charcoal"><span className="font-mono text-forest">{rack.rackCode}</span> · {rack.name}</span>
                                  {canCreate && (
                                    <Button variant="secondary" className="px-2 py-0.5 text-[11px]" onClick={() => setShelfForm({ ...shelfForm, rackId: rack.id })}>
                                      + Shelf
                                    </Button>
                                  )}
                                </div>

                                {shelfForm.rackId === rack.id && (
                                  <div className="flex flex-wrap gap-2 pl-3">
                                    <input value={shelfForm.shelfCode} onChange={(e) => setShelfForm({ ...shelfForm, shelfCode: e.target.value })} placeholder="S01" className="rounded border border-canvas-border bg-white px-2.5 py-1 font-mono text-xs uppercase" />
                                    <input value={shelfForm.name} onChange={(e) => setShelfForm({ ...shelfForm, name: e.target.value })} placeholder="Shelf name" className="rounded border border-canvas-border bg-white px-2.5 py-1 text-xs" />
                                    <Button variant="primary" className="px-2.5 py-1 text-xs" onClick={() => addShelf.mutate()}>Save</Button>
                                  </div>
                                )}

                                <div className="space-y-1.5 pl-3">
                                  {rack.shelves.map((shelf) => (
                                    <div key={shelf.id} className="rounded border border-canvas-border bg-white p-2 space-y-1.5">
                                      <div className="flex items-center justify-between">
                                        <span className="text-xs font-medium text-charcoal"><span className="font-mono">{shelf.shelfCode}</span> · {shelf.name}</span>
                                        {canCreate && (
                                          <Button variant="secondary" className="px-2 py-0.5 text-[11px]" onClick={() => setBinForm({ ...binForm, shelfId: shelf.id })}>
                                            + Bin
                                          </Button>
                                        )}
                                      </div>

                                      {binForm.shelfId === shelf.id && (
                                        <div className="flex flex-wrap gap-2 pl-2">
                                          <input value={binForm.binCode} onChange={(e) => setBinForm({ ...binForm, binCode: e.target.value })} placeholder="B001" className="rounded border border-canvas-border px-2 py-1 font-mono text-xs uppercase" />
                                          <input value={binForm.name} onChange={(e) => setBinForm({ ...binForm, name: e.target.value })} placeholder="Bin name" className="rounded border border-canvas-border px-2 py-1 text-xs" />
                                          <input value={binForm.barcode} onChange={(e) => setBinForm({ ...binForm, barcode: e.target.value })} placeholder="Barcode (opt)" className="rounded border border-canvas-border px-2 py-1 font-mono text-xs" />
                                          <Button variant="primary" className="px-2 py-1 text-xs" onClick={() => addBin.mutate()}>Save</Button>
                                        </div>
                                      )}

                                      {shelf.bins.length > 0 && (
                                        <div className="flex flex-wrap gap-2 pl-2 pt-1">
                                          {shelf.bins.map((bin) => (
                                            <button
                                              key={bin.id}
                                              type="button"
                                              onClick={() => copyPath(bin.locationPath)}
                                              title="Click to copy canonical location path"
                                              className="inline-flex items-center gap-1.5 rounded-md border border-emerald-border bg-emerald-soft px-2.5 py-1 font-mono text-[11px] font-semibold text-forest hover:bg-forest-muted"
                                            >
                                              <span>{bin.locationPath}</span>
                                              {copiedPath === bin.locationPath ? <Check className="h-3 w-3" /> : <Copy className="h-3 w-3 opacity-70" />}
                                            </button>
                                          ))}
                                        </div>
                                      )}
                                    </div>
                                  ))}
                                </div>
                              </div>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </AppShell>
  );
}
