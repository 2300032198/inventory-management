export type RequisitionStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'REJECTED' | 'CONVERTED' | 'CANCELLED';

export type PurchaseOrderStatus =
  | 'DRAFT'
  | 'PENDING_APPROVAL'
  | 'CHANGES_REQUESTED'
  | 'APPROVED'
  | 'REJECTED'
  | 'PARTIALLY_RECEIVED'
  | 'FULLY_RECEIVED'
  | 'CLOSED'
  | 'CANCELLED';

export type GrnStatus = 'DRAFT' | 'SUBMITTED' | 'ACCEPTED' | 'REJECTED' | 'CANCELLED';

export type ReceiptIntegrationStatus = 'PENDING' | 'PROCESSING' | 'SUCCEEDED' | 'RETRY_PENDING' | 'FAILED';

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface RequisitionItem {
  id: string;
  productId: string;
  supplierId?: string | null;
  unitOfMeasure: string;
  requestedQuantity: number;
  estimatedUnitPrice: number;
  lineEstimate: number;
  notes?: string | null;
}

export interface Requisition {
  id: string;
  requisitionNumber: string;
  requesterId: string;
  warehouseId?: string | null;
  status: RequisitionStatus;
  currency: string;
  estimatedTotal: number;
  notes?: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  items: RequisitionItem[];
}

export interface PurchaseOrderItem {
  id: string;
  productId: string;
  productSkuSnapshot?: string | null;
  productNameSnapshot?: string | null;
  unitOfMeasure: string;
  orderedQuantity: number;
  receivedQuantity: number;
  outstandingQuantity: number;
  unitPrice: number;
  taxRate: number;
  lineDiscount: number;
  lineTotal: number;
  notes?: string | null;
}

export interface PurchaseOrderApproval {
  id: string;
  approverId: string;
  decision: 'APPROVED' | 'REJECTED' | 'CHANGES_REQUESTED';
  comments?: string | null;
  approvalSequence: number;
  poVersion: number;
  decidedAt: string;
}

export interface PurchaseOrderStatusHistory {
  id: string;
  fromStatus?: PurchaseOrderStatus | null;
  toStatus: PurchaseOrderStatus;
  changedBy?: string | null;
  reason?: string | null;
  correlationId?: string | null;
  changedAt: string;
}

export interface PurchaseOrder {
  id: string;
  poNumber: string;
  requisitionId?: string | null;
  supplierId: string;
  supplierNameSnapshot?: string | null;
  deliveryWarehouseId: string;
  warehouseNameSnapshot?: string | null;
  orderDate: string;
  expectedDeliveryDate?: string | null;
  currency: string;
  subtotalAmount: number;
  taxAmount: number;
  discountAmount: number;
  totalAmount: number;
  paymentTerms?: string | null;
  deliveryInstructions?: string | null;
  notes?: string | null;
  status: PurchaseOrderStatus;
  version: number;
  createdAt: string;
  updatedAt: string;
  createdBy?: string | null;
  updatedBy?: string | null;
  items: PurchaseOrderItem[];
  approvals: PurchaseOrderApproval[];
  statusHistory: PurchaseOrderStatusHistory[];
}

export interface GrnItem {
  id: string;
  purchaseOrderItemId: string;
  productId: string;
  destinationBinId: string;
  unitOfMeasure: string;
  receivedQuantity: number;
  acceptedQuantity: number;
  rejectedQuantity: number;
  damagedQuantity: number;
  batchNumber?: string | null;
  expiryDate?: string | null;
  notes?: string | null;
}

export interface ReceiptIntegration {
  id: string;
  grnItemId: string;
  productId: string;
  warehouseId: string;
  binId: string;
  unitOfMeasure: string;
  acceptedQuantity: number;
  idempotencyKey: string;
  integrationStatus: ReceiptIntegrationStatus;
  attemptCount: number;
  nextAttemptAt?: string | null;
  lastError?: string | null;
  inventoryBalanceId?: string | null;
  completedAt?: string | null;
}

export interface Grn {
  id: string;
  grnNumber: string;
  purchaseOrderId: string;
  poNumber: string;
  warehouseId: string;
  status: GrnStatus;
  receivedBy?: string | null;
  inspectedBy?: string | null;
  receivedAt?: string | null;
  inspectedAt?: string | null;
  notes?: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  items: GrnItem[];
  receipts: ReceiptIntegration[];
}

export interface ProcurementSummary {
  draftPurchaseOrders: number;
  pendingApprovalPurchaseOrders: number;
  approvedPurchaseOrders: number;
  partiallyReceivedPurchaseOrders: number;
  fullyReceivedPurchaseOrders: number;
  closedPurchaseOrders: number;
  cancelledPurchaseOrders: number;
  draftGrns: number;
  acceptedGrns: number;
  pendingReceiptIntegrations: number;
  failedReceiptIntegrations: number;
  pendingOutboxEvents: number;
}

export interface SupplierSpend {
  supplierId: string;
  supplierName: string;
  orderCount: number;
  totalValue: number;
}

export interface ProcurementAnalytics {
  totalPurchaseOrders: number;
  totalPurchaseOrderValue: number;
  openCommitmentValue: number;
  pendingApprovalCount: number;
  approvedCount: number;
  rejectedCount: number;
  partiallyReceivedCount: number;
  fullyReceivedCount: number;
  totalOutstandingQuantity: number;
  averageGrnProcessingMinutes: number;
  topSuppliers: SupplierSpend[];
}
