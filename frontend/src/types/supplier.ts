export type SupplierStatus = 'UNDER_REVIEW' | 'ACTIVE' | 'SUSPENDED' | 'INACTIVE';
export type AddressType = 'REGISTERED' | 'BILLING' | 'SHIPPING' | 'WAREHOUSE' | 'OTHER';

export interface SupplierAddress {
  id: string;
  addressType: AddressType;
  addressLine1: string;
  addressLine2: string | null;
  city: string;
  state: string | null;
  postalCode: string | null;
  countryCode: string;
  primary: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface SupplierContact {
  id: string;
  name: string;
  designation: string | null;
  email: string;
  phone: string | null;
  primaryContact: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface SupplierProduct {
  id: string;
  supplierId: string;
  productId: string;
  supplierSku: string | null;
  supplierProductName: string | null;
  unitPrice: number;
  currency: string;
  minimumOrderQuantity: number;
  leadTimeDays: number | null;
  preferredSupplier: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Supplier {
  id: string;
  supplierCode: string;
  legalName: string;
  displayName: string;
  description: string | null;
  email: string;
  phone: string | null;
  website: string | null;
  taxIdentifier: string | null;
  registrationIdentifier: string | null;
  paymentTerms: string | null;
  currency: string;
  leadTimeDays: number | null;
  status: SupplierStatus;
  eligibleForProcurement: boolean;
  notes: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  createdBy: string | null;
  updatedBy: string | null;
  addresses: SupplierAddress[];
  contacts: SupplierContact[];
  products: SupplierProduct[];
}

export interface SupplierRequest {
  supplierCode: string;
  legalName: string;
  displayName: string;
  description?: string;
  email: string;
  phone?: string;
  website?: string;
  taxIdentifier?: string;
  registrationIdentifier?: string;
  paymentTerms?: string;
  currency: string;
  leadTimeDays?: number | null;
  status?: SupplierStatus;
  notes?: string;
}

export interface SupplierListParams {
  search?: string;
  status?: SupplierStatus | '';
  country?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}
