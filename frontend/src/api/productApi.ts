import { apiClient } from './client';
import type {
  Category,
  CategoryRequest,
  CategoryTreeNode,
  PagedResponse,
  Product,
  ProductListParams,
  ProductRequest,
} from '../types/product';

export const productApi = {
  async list(params: ProductListParams = {}): Promise<PagedResponse<Product>> {
    const query: Record<string, string | number | boolean> = {};
    if (params.search && params.search.trim()) query.search = params.search.trim();
    if (params.categoryId) query.categoryId = params.categoryId;
    if (typeof params.active === 'boolean') query.active = params.active;
    if (params.brand && params.brand.trim()) query.brand = params.brand.trim();
    if (params.page !== undefined) query.page = params.page;
    if (params.size !== undefined) query.size = params.size;
    if (params.sortBy) query.sortBy = params.sortBy;
    if (params.sortDir) query.sortDir = params.sortDir;

    const { data } = await apiClient.get<PagedResponse<Product>>('/api/v1/products', { params: query });
    return data;
  },

  async getById(id: string): Promise<Product> {
    const { data } = await apiClient.get<Product>(`/api/v1/products/${id}`);
    return data;
  },

  async create(payload: ProductRequest): Promise<Product> {
    const { data } = await apiClient.post<Product>('/api/v1/products', payload);
    return data;
  },

  async update(id: string, payload: ProductRequest): Promise<Product> {
    const { data } = await apiClient.put<Product>(`/api/v1/products/${id}`, payload);
    return data;
  },

  async deactivate(id: string): Promise<Product> {
    const { data } = await apiClient.delete<Product>(`/api/v1/products/${id}`);
    return data;
  },

  async uploadImage(id: string, file: File): Promise<Product> {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post<Product>(`/api/v1/products/${id}/image`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },
};

export const categoryApi = {
  async list(active?: boolean): Promise<Category[]> {
    const params = active === undefined ? undefined : { active };
    const { data } = await apiClient.get<Category[]>('/api/v1/categories', { params });
    return data;
  },

  async getHierarchy(active?: boolean): Promise<CategoryTreeNode[]> {
    const params = active === undefined ? undefined : { active };
    const { data } = await apiClient.get<CategoryTreeNode[]>('/api/v1/categories/hierarchy', { params });
    return data;
  },

  async create(payload: CategoryRequest): Promise<Category> {
    const { data } = await apiClient.post<Category>('/api/v1/categories', payload);
    return data;
  },

  async update(id: string, payload: CategoryRequest): Promise<Category> {
    const { data } = await apiClient.put<Category>(`/api/v1/categories/${id}`, payload);
    return data;
  },

  async deactivate(id: string): Promise<Category> {
    const { data } = await apiClient.delete<Category>(`/api/v1/categories/${id}`);
    return data;
  },
};
