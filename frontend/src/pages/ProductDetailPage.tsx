import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowLeft, Edit3, ImageOff, Package, Trash2 } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card';
import { productApi } from '../api/productApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function ProductDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { hasRole, hasPermission } = useAuth();

  const canUpdate = hasRole('ROLE_ADMIN') || hasPermission('PRODUCTS_UPDATE') || hasPermission('PRODUCTS_WRITE');
  const canDelete = hasRole('ROLE_ADMIN') || hasPermission('PRODUCTS_DELETE') || hasPermission('PRODUCTS_WRITE');

  const productQuery = useQuery({
    queryKey: ['product', id],
    queryFn: () => productApi.getById(id!),
    enabled: Boolean(id),
  });

  const deactivateMutation = useMutation({
    mutationFn: () => productApi.deactivate(id!),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['product', id] });
      queryClient.invalidateQueries({ queryKey: ['products'] });
    },
  });

  const product = productQuery.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-5xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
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
                {product?.name ?? 'Product Details'}
              </h1>
              {product && (
                <p className="font-mono text-xs text-charcoal-muted">SKU: {product.sku}</p>
              )}
            </div>
          </div>

          {product && (
            <div className="flex items-center gap-2">
              {canUpdate && (
                <Button variant="secondary" onClick={() => navigate(`/products/${product.id}/edit`)}>
                  <Edit3 className="h-4 w-4" aria-hidden="true" />
                  Edit
                </Button>
              )}
              {canDelete && product.active && (
                <Button
                  variant="danger"
                  loading={deactivateMutation.isPending}
                  onClick={() => deactivateMutation.mutate()}
                >
                  <Trash2 className="h-4 w-4" aria-hidden="true" />
                  Deactivate
                </Button>
              )}
            </div>
          )}
        </div>

        {productQuery.isLoading ? (
          <Card className="flex flex-col items-center justify-center gap-3 py-16 text-charcoal-muted">
            <div className="h-7 w-7 animate-spin rounded-full border-2 border-canvas-border border-t-emerald" />
            <p className="text-sm font-medium">Loading product…</p>
          </Card>
        ) : productQuery.isError || !product ? (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-4 text-sm text-danger-text"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" aria-hidden="true" />
            <span>{extractApiError(productQuery.error).message}</span>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            <Card className="lg:col-span-4">
              <CardHeader>
                <CardTitle>Product Image</CardTitle>
              </CardHeader>
              <CardContent>
                {product.image?.url ? (
                  <img
                    src={product.image.url}
                    alt={product.name}
                    className="aspect-square w-full rounded-lg border border-canvas-border object-cover"
                  />
                ) : (
                  <div className="flex aspect-square w-full flex-col items-center justify-center rounded-lg border border-dashed border-canvas-border bg-canvas text-charcoal-muted">
                    <ImageOff className="h-8 w-8" aria-hidden="true" />
                    <p className="mt-2 text-xs">No image uploaded</p>
                  </div>
                )}
              </CardContent>
            </Card>

            <Card className="lg:col-span-8">
              <CardHeader>
                <div className="flex items-center gap-2">
                  <Package className="h-4 w-4 text-forest" aria-hidden="true" />
                  <CardTitle>Specifications &amp; Metadata</CardTitle>
                </div>
                <Badge tone={product.active ? 'emerald' : 'neutral'}>
                  {product.active ? 'Active' : 'Inactive'}
                </Badge>
              </CardHeader>
              <CardContent className="space-y-5">
                {product.description && (
                  <p className="text-sm leading-relaxed text-charcoal-secondary">{product.description}</p>
                )}

                <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  {[
                    { label: 'SKU', value: product.sku, mono: true },
                    { label: 'Barcode', value: product.barcode || '—', mono: true },
                    { label: 'Category', value: product.categoryName },
                    { label: 'Brand', value: product.brand || '—' },
                    { label: 'Unit of Measure', value: product.unitOfMeasure },
                    { label: 'Product Type', value: product.productType },
                    { label: 'Created At', value: new Date(product.createdAt).toLocaleString() },
                    { label: 'Updated At', value: new Date(product.updatedAt).toLocaleString() },
                  ].map((item) => (
                    <div key={item.label} className="rounded-lg border border-canvas-border bg-canvas p-3">
                      <dt className="text-[11px] font-medium uppercase tracking-wider text-charcoal-muted">
                        {item.label}
                      </dt>
                      <dd
                        className={`mt-1 text-sm font-semibold text-charcoal ${
                          item.mono ? 'font-mono' : ''
                        }`}
                      >
                        {item.value}
                      </dd>
                    </div>
                  ))}
                </dl>
              </CardContent>
            </Card>
          </div>
        )}
      </div>
    </AppShell>
  );
}
