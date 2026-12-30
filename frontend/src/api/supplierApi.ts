import { apiClient } from './client';
import type { PagedResponse } from '../types/product';
import type {
  Supplier,
  SupplierAddress,
  SupplierContact,
  SupplierListParams,
  SupplierProduct,
  SupplierRequest,
  SupplierStatus,
} from '../types/supplier';

export const supplierApi = {
  async list(params: SupplierListParams = {}): Promise<PagedResponse<Supplier>> {
    const query: Record<string, string | number> = {};
    if (params.search?.trim()) query.search = params.search.trim();
    if (params.status) query.status = params.status;
    if (params.country?.trim()) query.country = params.country.trim();
    if (params.page !== undefined) query.page = params.page;
    if (params.size !== undefined) query.size = params.size;
    if (params.sortBy) query.sortBy = params.sortBy;
    if (params.sortDir) query.sortDir = params.sortDir;

    const { data } = await apiClient.get<PagedResponse<Supplier>>('/api/v1/suppliers', { params: query });
    return data;
  },

  async getById(id: string): Promise<Supplier> {
    const { data } = await apiClient.get<Supplier>(`/api/v1/suppliers/${id}`);
    return data;
  },

  async create(payload: SupplierRequest): Promise<Supplier> {
    const { data } = await apiClient.post<Supplier>('/api/v1/suppliers', payload);
    return data;
  },

  async update(id: string, payload: SupplierRequest): Promise<Supplier> {
    const { data } = await apiClient.put<Supplier>(`/api/v1/suppliers/${id}`, payload);
    return data;
  },

  async changeStatus(id: string, status: SupplierStatus): Promise<Supplier> {
    const { data } = await apiClient.patch<Supplier>(`/api/v1/suppliers/${id}/status`, { status });
    return data;
  },

  async deactivate(id: string): Promise<Supplier> {
    const { data } = await apiClient.delete<Supplier>(`/api/v1/suppliers/${id}`);
    return data;
  },

  async addContact(
    supplierId: string,
    payload: { name: string; designation?: string; email: string; phone?: string; primaryContact: boolean },
  ): Promise<SupplierContact> {
    const { data } = await apiClient.post<SupplierContact>(`/api/v1/suppliers/${supplierId}/contacts`, payload);
    return data;
  },

  async addAddress(
    supplierId: string,
    payload: {
      addressType: string;
      addressLine1: string;
      addressLine2?: string;
      city: string;
      state?: string;
      postalCode?: string;
      countryCode: string;
      primary: boolean;
    },
  ): Promise<SupplierAddress> {
    const { data } = await apiClient.post<SupplierAddress>(`/api/v1/suppliers/${supplierId}/addresses`, payload);
    return data;
  },

  async linkProduct(
    supplierId: string,
    payload: {
      productId: string;
      supplierSku?: string;
      supplierProductName?: string;
      unitPrice: number;
      currency: string;
      minimumOrderQuantity: number;
      leadTimeDays?: number | null;
      preferredSupplier: boolean;
    },
  ): Promise<SupplierProduct> {
    const { data } = await apiClient.post<SupplierProduct>(`/api/v1/suppliers/${supplierId}/products`, payload);
    return data;
  },
};
