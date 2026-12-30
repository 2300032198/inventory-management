import { apiClient } from './client';
import type {
  Grn,
  GrnStatus,
  PagedResponse,
  ProcurementAnalytics,
  ProcurementSummary,
  PurchaseOrder,
  PurchaseOrderStatus,
  Requisition,
  RequisitionStatus,
} from '../types/procurement';

export const procurementApi = {
  getSummary: async (): Promise<ProcurementSummary> => {
    const res = await apiClient.get<ProcurementSummary>('/api/v1/procurement/summary');
    return res.data;
  },

  getAnalytics: async (): Promise<ProcurementAnalytics> => {
    const res = await apiClient.get<ProcurementAnalytics>('/api/v1/procurement/analytics');
    return res.data;
  },

  listRequisitions: async (params?: {
    status?: RequisitionStatus;
    page?: number;
    size?: number;
  }): Promise<PagedResponse<Requisition>> => {
    const res = await apiClient.get<PagedResponse<Requisition>>('/api/v1/procurement/requisitions', { params });
    return res.data;
  },

  createRequisition: async (payload: {
    warehouseId?: string;
    currency?: string;
    notes?: string;
    items: Array<{
      productId: string;
      supplierId?: string;
      unitOfMeasure?: string;
      requestedQuantity: number;
      estimatedUnitPrice: number;
      notes?: string;
    }>;
  }): Promise<Requisition> => {
    const res = await apiClient.post<Requisition>('/api/v1/procurement/requisitions', payload);
    return res.data;
  },

  submitRequisition: async (id: string): Promise<Requisition> => {
    const res = await apiClient.post<Requisition>(`/api/v1/procurement/requisitions/${id}/submit`);
    return res.data;
  },

  listPurchaseOrders: async (params?: {
    status?: PurchaseOrderStatus;
    search?: string;
    page?: number;
    size?: number;
  }): Promise<PagedResponse<PurchaseOrder>> => {
    const res = await apiClient.get<PagedResponse<PurchaseOrder>>('/api/v1/procurement/purchase-orders', { params });
    return res.data;
  },

  getPurchaseOrder: async (id: string): Promise<PurchaseOrder> => {
    const res = await apiClient.get<PurchaseOrder>(`/api/v1/procurement/purchase-orders/${id}`);
    return res.data;
  },

  createPurchaseOrder: async (
    payload: {
      requisitionId?: string;
      supplierId: string;
      deliveryWarehouseId: string;
      expectedDeliveryDate?: string;
      currency?: string;
      paymentTerms?: string;
      notes?: string;
      items: Array<{
        productId: string;
        unitOfMeasure?: string;
        orderedQuantity: number;
        unitPrice: number;
        taxRate?: number;
        lineDiscount?: number;
      }>;
    },
    idempotencyKey?: string,
  ): Promise<PurchaseOrder> => {
    const res = await apiClient.post<PurchaseOrder>('/api/v1/procurement/purchase-orders', payload, {
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined,
    });
    return res.data;
  },

  submitPurchaseOrder: async (id: string): Promise<PurchaseOrder> => {
    const res = await apiClient.post<PurchaseOrder>(`/api/v1/procurement/purchase-orders/${id}/submit`);
    return res.data;
  },

  approvePurchaseOrder: async (id: string, comments?: string, expectedVersion?: number): Promise<PurchaseOrder> => {
    const res = await apiClient.post<PurchaseOrder>(`/api/v1/procurement/purchase-orders/${id}/approve`, {
      comments,
      expectedVersion,
    });
    return res.data;
  },

  rejectPurchaseOrder: async (id: string, comments?: string, expectedVersion?: number): Promise<PurchaseOrder> => {
    const res = await apiClient.post<PurchaseOrder>(`/api/v1/procurement/purchase-orders/${id}/reject`, {
      comments,
      expectedVersion,
    });
    return res.data;
  },

  cancelPurchaseOrder: async (id: string, reason?: string): Promise<PurchaseOrder> => {
    const res = await apiClient.post<PurchaseOrder>(`/api/v1/procurement/purchase-orders/${id}/cancel`, { reason });
    return res.data;
  },

  listGrns: async (params?: { status?: GrnStatus; page?: number; size?: number }): Promise<PagedResponse<Grn>> => {
    const res = await apiClient.get<PagedResponse<Grn>>('/api/v1/procurement/grns', { params });
    return res.data;
  },

  getGrn: async (id: string): Promise<Grn> => {
    const res = await apiClient.get<Grn>(`/api/v1/procurement/grns/${id}`);
    return res.data;
  },

  createGrn: async (payload: {
    purchaseOrderId: string;
    notes?: string;
    items: Array<{
      purchaseOrderItemId: string;
      destinationBinId: string;
      receivedQuantity: number;
      acceptedQuantity: number;
      rejectedQuantity?: number;
      damagedQuantity?: number;
      batchNumber?: string;
      expiryDate?: string;
    }>;
  }): Promise<Grn> => {
    const res = await apiClient.post<Grn>('/api/v1/procurement/grns', payload);
    return res.data;
  },

  acceptGrn: async (id: string, notes?: string): Promise<Grn> => {
    const res = await apiClient.post<Grn>(`/api/v1/procurement/grns/${id}/accept`, { notes });
    return res.data;
  },

  rejectGrn: async (id: string, notes?: string): Promise<Grn> => {
    const res = await apiClient.post<Grn>(`/api/v1/procurement/grns/${id}/reject`, { notes });
    return res.data;
  },
};
