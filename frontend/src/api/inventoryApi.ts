import { apiClient } from './client';
import type { PagedResponse } from '../types/product';
import type {
  InventoryPolicy,
  ReconciliationRun,
  Reservation,
  StockBalance,
  StockLedgerEntry,
  StockTransfer,
} from '../types/inventory';

function makeKey(): string {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto
    ? crypto.randomUUID()
    : `key-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}

export const inventoryApi = {
  async listBalances(params: { productId?: string; warehouseId?: string; binId?: string; page?: number; size?: number } = {}) {
    const { data } = await apiClient.get<PagedResponse<StockBalance>>('/api/v1/inventory/balances', { params });
    return data;
  },

  async receive(payload: {
    productId: string; warehouseId: string; binId: string; quantity: number;
    unitOfMeasure: string; reasonCode?: string; notes?: string; openingBalance?: boolean;
  }, idempotencyKey = makeKey()) {
    const { data } = await apiClient.post<StockBalance>('/api/v1/inventory/receipts', payload, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
    return data;
  },

  async issue(payload: {
    productId: string; warehouseId: string; binId: string; quantity: number;
    unitOfMeasure: string; reasonCode?: string; notes?: string;
  }, idempotencyKey = makeKey()) {
    const { data } = await apiClient.post<StockBalance>('/api/v1/inventory/issues', payload, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
    return data;
  },

  async adjust(payload: {
    productId: string; warehouseId: string; binId: string; quantityDelta: number;
    unitOfMeasure: string; reasonCode: string; notes?: string;
  }, idempotencyKey = makeKey()) {
    const { data } = await apiClient.post<StockBalance>('/api/v1/inventory/adjustments', payload, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
    return data;
  },

  async listLedger(params: { productId?: string; warehouseId?: string; binId?: string; page?: number; size?: number } = {}) {
    const { data } = await apiClient.get<PagedResponse<StockLedgerEntry>>('/api/v1/inventory/ledger', { params });
    return data;
  },

  async listReservations(params: { status?: string; page?: number; size?: number } = {}) {
    const { data } = await apiClient.get<PagedResponse<Reservation>>('/api/v1/inventory/reservations', { params });
    return data;
  },

  async releaseReservation(id: string) {
    const { data } = await apiClient.post<Reservation>(`/api/v1/inventory/reservations/${id}/release`, {});
    return data;
  },

  async consumeReservation(id: string) {
    const { data } = await apiClient.post<Reservation>(`/api/v1/inventory/reservations/${id}/consume`, {}, {
      headers: { 'Idempotency-Key': makeKey() },
    });
    return data;
  },

  async listTransfers(params: { status?: string; page?: number; size?: number } = {}) {
    const { data } = await apiClient.get<PagedResponse<StockTransfer>>('/api/v1/inventory/transfers', { params });
    return data;
  },

  async approveTransfer(id: string) {
    const { data } = await apiClient.post<StockTransfer>(`/api/v1/inventory/transfers/${id}/approve`);
    return data;
  },

  async dispatchTransfer(id: string) {
    const { data } = await apiClient.post<StockTransfer>(`/api/v1/inventory/transfers/${id}/dispatch`, {}, {
      headers: { 'Idempotency-Key': makeKey() },
    });
    return data;
  },

  async receiveTransfer(id: string, items: { transferItemId: string; receivedQuantity: number }[]) {
    const { data } = await apiClient.post<StockTransfer>(
      `/api/v1/inventory/transfers/${id}/receive`,
      { items },
      { headers: { 'Idempotency-Key': makeKey() } },
    );
    return data;
  },

  async listReconciliations() {
    const { data } = await apiClient.get<PagedResponse<ReconciliationRun>>('/api/v1/inventory/reconciliation');
    return data;
  },

  async runReconciliation(scope: string, scopeId?: string) {
    const { data } = await apiClient.post<ReconciliationRun>('/api/v1/inventory/reconciliation', {
      scope, scopeId: scopeId || null,
    });
    return data;
  },

  async listPolicies() {
    const { data } = await apiClient.get<InventoryPolicy[]>('/api/v1/inventory/policies');
    return data;
  },

  async createPolicy(payload: {
    productId: string; warehouseId: string; binId?: string;
    minimumQuantity: number; reorderPoint: number; safetyStock: number; maximumQuantity?: number | null;
  }) {
    const { data } = await apiClient.post<InventoryPolicy>('/api/v1/inventory/policies', payload);
    return data;
  },
};
