export type MovementType =
  | 'OPENING_BALANCE'
  | 'RECEIPT'
  | 'ISSUE'
  | 'ADJUSTMENT_INCREASE'
  | 'ADJUSTMENT_DECREASE'
  | 'RESERVATION'
  | 'RESERVATION_RELEASE'
  | 'RESERVATION_CONSUMPTION'
  | 'TRANSFER_OUT'
  | 'TRANSFER_IN'
  | 'REVERSAL';

export type ReservationStatus =
  | 'ACTIVE'
  | 'PARTIALLY_CONSUMED'
  | 'CONSUMED'
  | 'RELEASED'
  | 'EXPIRED'
  | 'CANCELLED';

export type TransferStatus =
  | 'DRAFT'
  | 'REQUESTED'
  | 'APPROVED'
  | 'IN_TRANSIT'
  | 'PARTIALLY_RECEIVED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REJECTED';

export interface StockBalance {
  id: string;
  productId: string;
  warehouseId: string;
  binId: string;
  unitOfMeasure: string;
  onHandQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  version: number;
  updatedAt: string;
}

export interface StockLedgerEntry {
  id: string;
  movementId: string;
  productId: string;
  warehouseId: string;
  binId: string;
  movementType: MovementType;
  quantityDelta: number;
  quantityBefore: number;
  quantityAfter: number;
  unitOfMeasure: string;
  referenceType: string | null;
  referenceId: string | null;
  correlationId: string | null;
  idempotencyKey: string | null;
  reasonCode: string | null;
  notes: string | null;
  actorId: string | null;
  occurredAt: string;
}

export interface ReservationItem {
  id: string;
  productId: string;
  warehouseId: string;
  binId: string;
  requestedQuantity: number;
  reservedQuantity: number;
  consumedQuantity: number;
  releasedQuantity: number;
  remainingQuantity: number;
  unitOfMeasure: string;
}

export interface Reservation {
  id: string;
  reservationNumber: string;
  referenceType: string;
  referenceId: string;
  status: ReservationStatus;
  expiresAt: string | null;
  createdBy: string | null;
  createdAt: string;
  updatedAt: string;
  items: ReservationItem[];
}

export interface TransferItem {
  id: string;
  productId: string;
  sourceBinId: string;
  destinationBinId: string;
  requestedQuantity: number;
  dispatchedQuantity: number;
  receivedQuantity: number;
  inTransitQuantity: number;
  unitOfMeasure: string;
}

export interface StockTransfer {
  id: string;
  transferNumber: string;
  sourceWarehouseId: string;
  destinationWarehouseId: string;
  status: TransferStatus;
  reason: string | null;
  requestedBy: string | null;
  approvedBy: string | null;
  dispatchedAt: string | null;
  receivedAt: string | null;
  createdAt: string;
  updatedAt: string;
  items: TransferItem[];
}

export interface InventoryPolicy {
  id: string;
  productId: string;
  warehouseId: string;
  binId: string | null;
  minimumQuantity: number;
  reorderPoint: number;
  safetyStock: number;
  maximumQuantity: number | null;
  lowStockAlertActive: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ReconciliationRun {
  id: string;
  scope: string;
  scopeId: string | null;
  status: string;
  mismatchCount: number;
  detailsJson: string | null;
  initiatedBy: string | null;
  startedAt: string;
  completedAt: string | null;
}
