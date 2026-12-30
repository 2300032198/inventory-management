import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Search, Check, X, Send, ClipboardList } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Card } from '../components/ui/Card';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { EmptyState } from '../components/ui/EmptyState';
import { procurementApi } from '../api/procurementApi';
import { extractApiError } from '../api/client';
import type { PurchaseOrderStatus } from '../types/procurement';

const STATUS_TONE: Record<PurchaseOrderStatus, BadgeTone> = {
  DRAFT: 'neutral',
  PENDING_APPROVAL: 'warning',
  CHANGES_REQUESTED: 'orange',
  APPROVED: 'emerald',
  REJECTED: 'danger',
  PARTIALLY_RECEIVED: 'orange',
  FULLY_RECEIVED: 'forest',
  CLOSED: 'forest',
  CANCELLED: 'danger',
};

export function PurchaseOrdersPage() {
  const qc = useQueryClient();
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [search, setSearch] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  const [supplierId, setSupplierId] = useState('');
  const [warehouseId, setWarehouseId] = useState('');
  const [productId, setProductId] = useState('');
  const [quantity, setQuantity] = useState('10');
  const [unitPrice, setUnitPrice] = useState('25.00');
  const [currency, setCurrency] = useState('USD');

  const { data, isLoading, isError } = useQuery({
    queryKey: ['purchase-orders', statusFilter, search],
    queryFn: () =>
      procurementApi.listPurchaseOrders({
        status: (statusFilter || undefined) as PurchaseOrderStatus | undefined,
        search: search || undefined,
      }),
  });

  const invalidate = () => {
    qc.invalidateQueries({ queryKey: ['purchase-orders'] });
    qc.invalidateQueries({ queryKey: ['procurement-summary'] });
  };

  const createMutation = useMutation({
    mutationFn: () =>
      procurementApi.createPurchaseOrder(
        {
          supplierId: supplierId.trim(),
          deliveryWarehouseId: warehouseId.trim(),
          currency: currency.trim() || 'USD',
          items: [
            {
              productId: productId.trim(),
              unitOfMeasure: 'EACH',
              orderedQuantity: Number(quantity),
              unitPrice: Number(unitPrice),
            },
          ],
        },
        crypto.randomUUID(),
      ),
    onSuccess: (po) => {
      setFeedback({ type: 'ok', msg: `Created ${po.poNumber}` });
      setShowCreate(false);
      setSupplierId('');
      setWarehouseId('');
      setProductId('');
      invalidate();
    },
    onError: (err) => setFeedback({ type: 'err', msg: extractApiError(err).message }),
  });

  const actionMutation = useMutation({
    mutationFn: async (args: { type: 'submit' | 'approve' | 'reject' | 'cancel'; id: string; version?: number }) => {
      if (args.type === 'submit') return procurementApi.submitPurchaseOrder(args.id);
      if (args.type === 'approve') return procurementApi.approvePurchaseOrder(args.id, 'Approved', args.version);
      if (args.type === 'reject') return procurementApi.rejectPurchaseOrder(args.id, 'Rejected', args.version);
      return procurementApi.cancelPurchaseOrder(args.id, 'Cancelled from UI');
    },
    onSuccess: (po) => {
      setFeedback({ type: 'ok', msg: `${po.poNumber} is now ${po.status}` });
      invalidate();
    },
    onError: (err) => setFeedback({ type: 'err', msg: extractApiError(err).message }),
  });

  const onCreate = (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    createMutation.mutate();
  };

  const orders = data?.content ?? [];

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-charcoal">Purchase Orders</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Manage draft orders, approval workflows, and receiving status.
            </p>
          </div>
          <Button onClick={() => setShowCreate((v) => !v)}>
            <Plus className="h-4 w-4" />
            New Purchase Order
          </Button>
        </div>

        {feedback && (
          <Card
            className={`p-3 text-sm ${
              feedback.type === 'ok'
                ? 'border-emerald-border bg-emerald-soft text-forest'
                : 'border-danger-border bg-danger-soft text-danger-text'
            }`}
          >
            {feedback.msg}
          </Card>
        )}

        {showCreate && (
          <Card className="p-5">
            <h2 className="text-sm font-semibold text-charcoal">Create Purchase Order</h2>
            <form onSubmit={onCreate} className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <input
                required
                placeholder="Supplier ID"
                value={supplierId}
                onChange={(e) => setSupplierId(e.target.value)}
                className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
              />
              <input
                required
                placeholder="Delivery Warehouse ID"
                value={warehouseId}
                onChange={(e) => setWarehouseId(e.target.value)}
                className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
              />
              <input
                required
                placeholder="Product ID"
                value={productId}
                onChange={(e) => setProductId(e.target.value)}
                className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
              />
              <input
                required
                type="number"
                step="0.0001"
                min="0.0001"
                placeholder="Quantity"
                value={quantity}
                onChange={(e) => setQuantity(e.target.value)}
                className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
              />
              <input
                required
                type="number"
                step="0.01"
                min="0"
                placeholder="Unit Price"
                value={unitPrice}
                onChange={(e) => setUnitPrice(e.target.value)}
                className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
              />
              <input
                maxLength={3}
                placeholder="Currency (USD)"
                value={currency}
                onChange={(e) => setCurrency(e.target.value.toUpperCase())}
                className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
              />
              <div className="flex gap-2 sm:col-span-2 lg:col-span-3">
                <Button type="submit" loading={createMutation.isPending}>
                  Create Draft PO
                </Button>
                <Button type="button" variant="secondary" onClick={() => setShowCreate(false)}>
                  Cancel
                </Button>
              </div>
            </form>
          </Card>
        )}

        <Card className="p-4">
          <div className="flex flex-wrap items-center gap-3">
            <div className="relative flex-1 min-w-[200px]">
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-charcoal-muted" />
              <input
                placeholder="Search PO number or supplier..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="w-full rounded-lg border border-canvas-border py-2 pl-9 pr-3 text-sm text-charcoal"
              />
            </div>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="rounded-lg border border-canvas-border px-3 py-2 text-sm text-charcoal"
            >
              <option value="">All Statuses</option>
              <option value="DRAFT">DRAFT</option>
              <option value="PENDING_APPROVAL">PENDING_APPROVAL</option>
              <option value="APPROVED">APPROVED</option>
              <option value="PARTIALLY_RECEIVED">PARTIALLY_RECEIVED</option>
              <option value="FULLY_RECEIVED">FULLY_RECEIVED</option>
              <option value="REJECTED">REJECTED</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>
          </div>
        </Card>

        {isError ? (
          <Card className="border-danger-border bg-danger-soft p-4 text-sm text-danger-text">
            Failed to load purchase orders.
          </Card>
        ) : isLoading ? (
          <Card className="p-8 text-center text-sm text-charcoal-muted">Loading purchase orders...</Card>
        ) : orders.length === 0 ? (
          <EmptyState
            icon={ClipboardList}
            title="No purchase orders found"
            description="Create your first draft purchase order to begin the procurement workflow."
          />
        ) : (
          <Card className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-canvas-border bg-canvas text-xs uppercase text-charcoal-muted">
                <tr>
                  <th className="px-4 py-3">PO Number</th>
                  <th className="px-4 py-3">Supplier</th>
                  <th className="px-4 py-3">Total</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-canvas-border">
                {orders.map((po) => (
                  <tr key={po.id} className="hover:bg-canvas/50">
                    <td className="px-4 py-3 font-semibold text-charcoal">
                      <Link to={`/procurement/purchase-orders/${po.id}`} className="text-forest hover:underline">
                        {po.poNumber}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-charcoal-secondary">{po.supplierNameSnapshot || po.supplierId}</td>
                    <td className="px-4 py-3 font-medium text-charcoal">
                      {po.currency} {Number(po.totalAmount).toFixed(2)}
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone={STATUS_TONE[po.status]}>{po.status}</Badge>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <div className="inline-flex gap-1.5">
                        {po.status === 'DRAFT' && (
                          <Button
                            variant="secondary"
                            className="px-2.5 py-1 text-xs"
                            onClick={() => actionMutation.mutate({ type: 'submit', id: po.id })}
                          >
                            <Send className="h-3 w-3" /> Submit
                          </Button>
                        )}
                        {po.status === 'PENDING_APPROVAL' && (
                          <>
                            <Button
                              variant="primary"
                              className="px-2.5 py-1 text-xs"
                              onClick={() => actionMutation.mutate({ type: 'approve', id: po.id, version: po.version })}
                            >
                              <Check className="h-3 w-3" /> Approve
                            </Button>
                            <Button
                              variant="danger"
                              className="px-2.5 py-1 text-xs"
                              onClick={() => actionMutation.mutate({ type: 'reject', id: po.id, version: po.version })}
                            >
                              <X className="h-3 w-3" /> Reject
                            </Button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </Card>
        )}
      </div>
    </AppShell>
  );
}
