import { apiClient } from './client';
import type { PagedResponse } from '../types/product';
import type {
  AisleNode,
  BinNode,
  BinType,
  LocationStatus,
  RackNode,
  ShelfNode,
  Warehouse,
  WarehouseHierarchy,
  WarehouseListParams,
  WarehouseRequest,
  WarehouseStatus,
  ZoneNode,
  ZoneType,
} from '../types/warehouse';

export const warehouseApi = {
  async list(params: WarehouseListParams = {}): Promise<PagedResponse<Warehouse>> {
    const query: Record<string, string | number> = {};
    if (params.search?.trim()) query.search = params.search.trim();
    if (params.status) query.status = params.status;
    if (params.country?.trim()) query.country = params.country.trim();
    if (params.page !== undefined) query.page = params.page;
    if (params.size !== undefined) query.size = params.size;
    if (params.sortBy) query.sortBy = params.sortBy;
    if (params.sortDir) query.sortDir = params.sortDir;

    const { data } = await apiClient.get<PagedResponse<Warehouse>>('/api/v1/warehouses', { params: query });
    return data;
  },

  async getById(id: string): Promise<Warehouse> {
    const { data } = await apiClient.get<Warehouse>(`/api/v1/warehouses/${id}`);
    return data;
  },

  async create(payload: WarehouseRequest): Promise<Warehouse> {
    const { data } = await apiClient.post<Warehouse>('/api/v1/warehouses', payload);
    return data;
  },

  async update(id: string, payload: WarehouseRequest): Promise<Warehouse> {
    const { data } = await apiClient.put<Warehouse>(`/api/v1/warehouses/${id}`, payload);
    return data;
  },

  async changeStatus(id: string, status: WarehouseStatus): Promise<Warehouse> {
    const { data } = await apiClient.patch<Warehouse>(`/api/v1/warehouses/${id}/status`, { status });
    return data;
  },

  async deactivate(id: string): Promise<Warehouse> {
    const { data } = await apiClient.delete<Warehouse>(`/api/v1/warehouses/${id}`);
    return data;
  },

  async getHierarchy(id: string): Promise<WarehouseHierarchy> {
    const { data } = await apiClient.get<WarehouseHierarchy>(`/api/v1/warehouses/${id}/hierarchy`);
    return data;
  },

  async createZone(
    warehouseId: string,
    payload: { zoneCode: string; name: string; description?: string; zoneType: ZoneType },
  ): Promise<ZoneNode> {
    const { data } = await apiClient.post<ZoneNode>(`/api/v1/warehouses/${warehouseId}/zones`, payload);
    return data;
  },

  async createAisle(
    warehouseId: string,
    zoneId: string,
    payload: { aisleCode: string; name: string },
  ): Promise<AisleNode> {
    const { data } = await apiClient.post<AisleNode>(
      `/api/v1/warehouses/${warehouseId}/zones/${zoneId}/aisles`,
      payload,
    );
    return data;
  },

  async createRack(
    warehouseId: string,
    aisleId: string,
    payload: { rackCode: string; name: string; rackType?: string; maximumCapacity?: number | null; capacityUnit?: string },
  ): Promise<RackNode> {
    const { data } = await apiClient.post<RackNode>(
      `/api/v1/warehouses/${warehouseId}/aisles/${aisleId}/racks`,
      payload,
    );
    return data;
  },

  async createShelf(
    warehouseId: string,
    rackId: string,
    payload: { shelfCode: string; name: string; levelNumber?: number | null; maximumCapacity?: number | null; capacityUnit?: string },
  ): Promise<ShelfNode> {
    const { data } = await apiClient.post<ShelfNode>(
      `/api/v1/warehouses/${warehouseId}/racks/${rackId}/shelves`,
      payload,
    );
    return data;
  },

  async createBin(
    warehouseId: string,
    shelfId: string,
    payload: {
      binCode: string;
      name: string;
      barcode?: string;
      binType: BinType;
      maximumCapacity?: number | null;
      capacityUnit?: string;
    },
  ): Promise<BinNode> {
    const { data } = await apiClient.post<BinNode>(
      `/api/v1/warehouses/${warehouseId}/shelves/${shelfId}/bins`,
      payload,
    );
    return data;
  },

  async setBinStatus(warehouseId: string, binId: string, status: LocationStatus): Promise<BinNode> {
    const { data } = await apiClient.patch<BinNode>(
      `/api/v1/warehouses/${warehouseId}/bins/${binId}/status`,
      { status },
    );
    return data;
  },
};
