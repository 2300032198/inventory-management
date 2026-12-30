export type WarehouseStatus = 'ACTIVE' | 'INACTIVE' | 'UNDER_MAINTENANCE' | 'CLOSED';
export type LocationStatus = 'ACTIVE' | 'INACTIVE';
export type ZoneType =
  | 'RECEIVING'
  | 'STORAGE'
  | 'PICKING'
  | 'PACKING'
  | 'SHIPPING'
  | 'RETURNS'
  | 'QUARANTINE'
  | 'COLD_STORAGE';
export type BinType =
  | 'STANDARD'
  | 'BULK'
  | 'PALLET'
  | 'PICK_FACE'
  | 'TEMPERATURE_CONTROLLED'
  | 'SECURE';

export interface Warehouse {
  id: string;
  warehouseCode: string;
  name: string;
  description: string | null;
  warehouseType: string;
  status: WarehouseStatus;
  addressLine1: string;
  addressLine2: string | null;
  city: string;
  state: string | null;
  postalCode: string | null;
  countryCode: string;
  timezone: string;
  contactName: string | null;
  contactEmail: string | null;
  contactPhone: string | null;
  totalCapacity: number | null;
  capacityUnit: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  createdBy: string | null;
  updatedBy: string | null;
}

export interface WarehouseRequest {
  warehouseCode: string;
  name: string;
  description?: string;
  warehouseType: string;
  status?: WarehouseStatus;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state?: string;
  postalCode?: string;
  countryCode: string;
  timezone: string;
  contactName?: string;
  contactEmail?: string;
  contactPhone?: string;
  totalCapacity?: number | null;
  capacityUnit?: string;
}

export interface BinNode {
  id: string;
  shelfId: string;
  warehouseId: string;
  binCode: string;
  locationPath: string;
  name: string;
  barcode: string | null;
  binType: BinType;
  maximumCapacity: number | null;
  capacityUnit: string | null;
  status: LocationStatus;
}

export interface ShelfNode {
  id: string;
  rackId: string;
  shelfCode: string;
  name: string;
  levelNumber: number | null;
  maximumCapacity: number | null;
  capacityUnit: string | null;
  status: LocationStatus;
  bins: BinNode[];
}

export interface RackNode {
  id: string;
  aisleId: string;
  rackCode: string;
  name: string;
  rackType: string | null;
  maximumCapacity: number | null;
  capacityUnit: string | null;
  status: LocationStatus;
  shelves: ShelfNode[];
}

export interface AisleNode {
  id: string;
  zoneId: string;
  aisleCode: string;
  name: string;
  status: LocationStatus;
  racks: RackNode[];
}

export interface ZoneNode {
  id: string;
  warehouseId: string;
  zoneCode: string;
  name: string;
  description: string | null;
  zoneType: ZoneType;
  status: LocationStatus;
  aisles: AisleNode[];
}

export interface WarehouseHierarchy {
  warehouse: Warehouse;
  zones: ZoneNode[];
}

export interface WarehouseListParams {
  search?: string;
  status?: WarehouseStatus | '';
  country?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}
