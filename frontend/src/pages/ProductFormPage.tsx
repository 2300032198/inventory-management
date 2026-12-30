import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowLeft, Upload } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/Card';
import { categoryApi, productApi } from '../api/productApi';
import { extractApiError } from '../api/client';
import type { ProductRequest, ProductType } from '../types/product';

const productSchema = z.object({
  name: z.string().trim().min(1, 'Product name is required').max(200),
  description: z.string().max(2000).optional(),
  sku: z
    .string()
    .trim()
    .min(1, 'SKU is required')
    .max(64)
    .regex(/^[A-Za-z0-9._-]+$/, 'SKU may only contain letters, numbers, dots, underscores, and hyphens'),
  barcode: z
    .string()
    .trim()
    .max(64)
    .regex(/^$|^[A-Za-z0-9-]+$/, 'Barcode may only contain letters, numbers, and hyphens')
    .optional(),
  categoryId: z.string().min(1, 'Category is required'),
  brand: z.string().max(120).optional(),
  unitOfMeasure: z.string().trim().min(1, 'Unit of measure is required').max(32),
  productType: z.enum(['PHYSICAL', 'CONSUMABLE', 'BUNDLE', 'SERVICE']),
  imageUrl: z.string().max(500).optional(),
  active: z.boolean().optional(),
});

type ProductFormValues = z.infer<typeof productSchema>;

export function ProductFormPage() {
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState<string | null>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  const categoriesQuery = useQuery({
    queryKey: ['categories', 'active'],
    queryFn: () => categoryApi.list(true),
  });

  const productQuery = useQuery({
    queryKey: ['product', id],
    queryFn: () => productApi.getById(id!),
    enabled: isEdit,
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ProductFormValues>({
    resolver: zodResolver(productSchema),
    defaultValues: {
      name: '',
      description: '',
      sku: '',
      barcode: '',
      categoryId: '',
      brand: '',
      unitOfMeasure: 'EACH',
      productType: 'PHYSICAL',
      imageUrl: '',
      active: true,
    },
  });

  useEffect(() => {
    if (productQuery.data) {
      const p = productQuery.data;
      reset({
        name: p.name,
        description: p.description ?? '',
        sku: p.sku,
        barcode: p.barcode ?? '',
        categoryId: p.categoryId,
        brand: p.brand ?? '',
        unitOfMeasure: p.unitOfMeasure,
        productType: p.productType,
        imageUrl: p.image?.url ?? '',
        active: p.active,
      });
    }
  }, [productQuery.data, reset]);

  const saveMutation = useMutation({
    mutationFn: async (values: ProductFormValues) => {
      const payload: ProductRequest = {
        ...values,
        productType: values.productType as ProductType,
        barcode: values.barcode?.trim() || undefined,
        brand: values.brand?.trim() || undefined,
        description: values.description?.trim() || undefined,
        imageUrl: values.imageUrl?.trim() || undefined,
      };

      const saved = isEdit
        ? await productApi.update(id!, payload)
        : await productApi.create(payload);

      if (selectedFile) {
        return productApi.uploadImage(saved.id, selectedFile);
      }
      return saved;
    },
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ['products'] });
      queryClient.invalidateQueries({ queryKey: ['product', saved.id] });
      navigate(`/products/${saved.id}`, { replace: true });
    },
    onError: (err) => setServerError(extractApiError(err).message),
  });

  const onSubmit = (values: ProductFormValues) => {
    setServerError(null);
    saveMutation.mutate(values);
  };

  return (
    <AppShell>
      <div className="mx-auto max-w-4xl space-y-6">
        <div className="flex items-center gap-3">
          <Link
            to="/products"
            className="rounded-lg border border-canvas-border bg-white p-2 text-charcoal-secondary hover:bg-canvas hover:text-charcoal"
            aria-label="Back to products"
          >
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">
              {isEdit ? 'Edit Product' : 'Create Product'}
            </h1>
            <p className="text-sm text-charcoal-muted">
              {isEdit ? 'Update catalog metadata, SKU, or image.' : 'Add a new SKU to the StockFlow product catalog.'}
            </p>
          </div>
        </div>

        {serverError && (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" aria-hidden="true" />
            <span>{serverError}</span>
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} noValidate>
          <Card>
            <CardHeader>
              <div>
                <CardTitle>Product Details</CardTitle>
                <CardDescription>Required fields are validated before submission.</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="space-y-5">
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div className="sm:col-span-2">
                  <label htmlFor="name" className="block text-sm font-medium text-charcoal">
                    Product Name
                  </label>
                  <input
                    id="name"
                    {...register('name')}
                    placeholder="e.g., Industrial Barcode Scanner"
                    className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 text-sm text-charcoal focus:outline-none focus:ring-2 ${
                      errors.name ? 'border-danger focus:ring-danger/20' : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
                    }`}
                  />
                  {errors.name && <p className="mt-1 text-xs font-medium text-danger">{errors.name.message}</p>}
                </div>

                <div>
                  <label htmlFor="sku" className="block text-sm font-medium text-charcoal">
                    SKU
                  </label>
                  <input
                    id="sku"
                    {...register('sku')}
                    placeholder="SF-SCN-001"
                    className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 font-mono text-sm text-charcoal uppercase focus:outline-none focus:ring-2 ${
                      errors.sku ? 'border-danger focus:ring-danger/20' : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
                    }`}
                  />
                  {errors.sku && <p className="mt-1 text-xs font-medium text-danger">{errors.sku.message}</p>}
                </div>

                <div>
                  <label htmlFor="barcode" className="block text-sm font-medium text-charcoal">
                    Barcode <span className="text-xs text-charcoal-muted">(optional)</span>
                  </label>
                  <input
                    id="barcode"
                    {...register('barcode')}
                    placeholder="0123456789012"
                    className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 font-mono text-sm text-charcoal focus:outline-none focus:ring-2 ${
                      errors.barcode ? 'border-danger focus:ring-danger/20' : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
                    }`}
                  />
                  {errors.barcode && <p className="mt-1 text-xs font-medium text-danger">{errors.barcode.message}</p>}
                </div>

                <div>
                  <label htmlFor="categoryId" className="block text-sm font-medium text-charcoal">
                    Category
                  </label>
                  <select
                    id="categoryId"
                    {...register('categoryId')}
                    className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 text-sm text-charcoal focus:outline-none focus:ring-2 ${
                      errors.categoryId ? 'border-danger focus:ring-danger/20' : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
                    }`}
                  >
                    <option value="">Select a category…</option>
                    {categoriesQuery.data?.map((cat) => (
                      <option key={cat.id} value={cat.id}>
                        {cat.name}
                      </option>
                    ))}
                  </select>
                  {errors.categoryId && <p className="mt-1 text-xs font-medium text-danger">{errors.categoryId.message}</p>}
                </div>

                <div>
                  <label htmlFor="brand" className="block text-sm font-medium text-charcoal">
                    Brand <span className="text-xs text-charcoal-muted">(optional)</span>
                  </label>
                  <input
                    id="brand"
                    {...register('brand')}
                    placeholder="e.g., Zebra"
                    className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2.5 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                  />
                </div>

                <div>
                  <label htmlFor="unitOfMeasure" className="block text-sm font-medium text-charcoal">
                    Unit of Measure
                  </label>
                  <input
                    id="unitOfMeasure"
                    {...register('unitOfMeasure')}
                    placeholder="EACH, BOX, KG"
                    className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 text-sm text-charcoal uppercase focus:outline-none focus:ring-2 ${
                      errors.unitOfMeasure ? 'border-danger focus:ring-danger/20' : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
                    }`}
                  />
                  {errors.unitOfMeasure && <p className="mt-1 text-xs font-medium text-danger">{errors.unitOfMeasure.message}</p>}
                </div>

                <div>
                  <label htmlFor="productType" className="block text-sm font-medium text-charcoal">
                    Product Type
                  </label>
                  <select
                    id="productType"
                    {...register('productType')}
                    className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2.5 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                  >
                    <option value="PHYSICAL">Physical</option>
                    <option value="CONSUMABLE">Consumable</option>
                    <option value="BUNDLE">Bundle</option>
                    <option value="SERVICE">Service</option>
                  </select>
                </div>

                <div className="sm:col-span-2">
                  <label htmlFor="description" className="block text-sm font-medium text-charcoal">
                    Description
                  </label>
                  <textarea
                    id="description"
                    rows={3}
                    {...register('description')}
                    placeholder="Optional operational description or handling notes"
                    className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2.5 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                  />
                </div>

                <div className="sm:col-span-2">
                  <label htmlFor="imageUrl" className="block text-sm font-medium text-charcoal">
                    Image URL <span className="text-xs text-charcoal-muted">(optional metadata)</span>
                  </label>
                  <input
                    id="imageUrl"
                    {...register('imageUrl')}
                    placeholder="https://…"
                    className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2.5 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                  />
                </div>

                <div className="sm:col-span-2">
                  <label
                    htmlFor="imageFile"
                    className="flex cursor-pointer items-center justify-center gap-2 rounded-lg border border-dashed border-canvas-border bg-canvas px-4 py-5 text-sm text-charcoal-secondary hover:border-emerald hover:bg-emerald-soft/40"
                  >
                    <Upload className="h-4 w-4 text-forest" aria-hidden="true" />
                    <span>
                      {selectedFile
                        ? `Selected: ${selectedFile.name}`
                        : 'Upload product image (JPEG, PNG, WebP · max 5 MB)'}
                    </span>
                    <input
                      id="imageFile"
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      className="sr-only"
                      onChange={(e) => setSelectedFile(e.target.files?.[0] ?? null)}
                    />
                  </label>
                </div>

                {isEdit && (
                  <div className="flex items-center gap-2 sm:col-span-2">
                    <input
                      id="active"
                      type="checkbox"
                      {...register('active')}
                      className="h-4 w-4 rounded border-canvas-border text-emerald focus:ring-emerald"
                    />
                    <label htmlFor="active" className="text-sm font-medium text-charcoal">
                      Product is active
                    </label>
                  </div>
                )}
              </div>

              <div className="flex items-center justify-end gap-3 border-t border-canvas-border pt-4">
                <Link to="/products">
                  <Button type="button" variant="secondary">
                    Cancel
                  </Button>
                </Link>
                <Button type="submit" variant="primary" loading={saveMutation.isPending}>
                  {isEdit ? 'Save Changes' : 'Create Product'}
                </Button>
              </div>
            </CardContent>
          </Card>
        </form>
      </div>
    </AppShell>
  );
}
