export type ProductType = 'PHYSICAL' | 'CONSUMABLE' | 'BUNDLE' | 'SERVICE';

export interface ProductImageMetadata {
  storageKey: string | null;
  url: string | null;
  contentType: string | null;
  fileName: string | null;
  sizeBytes: number | null;
}

export interface Product {
  id: string;
  name: string;
  description: string | null;
  sku: string;
  barcode: string | null;
  categoryId: string;
  categoryName: string;
  brand: string | null;
  unitOfMeasure: string;
  productType: ProductType;
  image: ProductImageMetadata | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
  createdBy: string | null;
  updatedBy: string | null;
}

export interface ProductRequest {
  name: string;
  description?: string;
  sku: string;
  barcode?: string;
  categoryId: string;
  brand?: string;
  unitOfMeasure: string;
  productType: ProductType;
  imageUrl?: string;
  imageFileName?: string;
  imageContentType?: string;
  active?: boolean;
}

export interface Category {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  parentCategoryId: string | null;
  parentCategoryName: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CategoryTreeNode {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  parentCategoryId: string | null;
  active: boolean;
  children: CategoryTreeNode[];
}

export interface CategoryRequest {
  name: string;
  slug?: string;
  description?: string;
  parentCategoryId?: string;
  active?: boolean;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ProductListParams {
  search?: string;
  categoryId?: string;
  active?: boolean | '';
  brand?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}
