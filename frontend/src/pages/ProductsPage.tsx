import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  AlertCircle,
  ChevronLeft,
  ChevronRight,
  Edit3,
  Eye,
  Package,
  Plus,
  Search,
  Trash2,
} from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { categoryApi, productApi } from '../api/productApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function ProductsPage() {
  const { hasRole, hasPermission } = useAuth();
  const queryClient = useQueryClient();

  const canCreate = hasRole('ROLE_ADMIN') || hasPermission('PRODUCTS_CREATE') || hasPermission('PRODUCTS_WRITE');
  const canUpdate = hasRole('ROLE_ADMIN') || hasPermission('PRODUCTS_UPDATE') || hasPermission('PRODUCTS_WRITE');
  const canDelete = hasRole('ROLE_ADMIN') || hasPermission('PRODUCTS_DELETE') || hasPermission('PRODUCTS_WRITE');

  const [search, setSearch] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [statusFilter, setStatusFilter] = useState<'all' | 'active' | 'inactive'>('all');
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc');
  const [page, setPage] = useState(0);
  const [actionError, setActionError] = useState<string | null>(null);

  const activeParam = statusFilter === 'all' ? '' : statusFilter === 'active';

  const categoriesQuery = useQuery({
    queryKey: ['categories', 'all'],
    queryFn: () => categoryApi.list(),
  });

  const productsQuery = useQuery({
    queryKey: ['products', { search, categoryId, active: activeParam, page, sortBy, sortDir }],
    queryFn: () =>
      productApi.list({
        search,
        categoryId,
        active: activeParam,
        page,
        size: 10,
        sortBy,
        sortDir,
      }),
  });

  const deactivateMutation = useMutation({
    mutationFn: (id: string) => productApi.deactivate(id),
    onSuccess: () => {
      setActionError(null);
      queryClient.invalidateQueries({ queryKey: ['products'] });
    },
    onError: (err) => setActionError(extractApiError(err).message),
  });

  const data = productsQuery.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Product Catalog</h1>
            <p className="mt-1 text-sm text-charcoal-muted">
              Manage SKUs, barcodes, categories, and product lifecycle states.
            </p>
          </div>
          {canCreate && (
            <Link to="/products/new">
              <Button variant="primary">
                <Plus className="h-4 w-4" aria-hidden="true" />
                Add Product
              </Button>
            </Link>
          )}
        </div>

        {/* Filters */}
        <Card className="p-4">
          <div className="grid grid-cols-1 gap-3 md:grid-cols-12">
            <div className="relative md:col-span-5">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-charcoal-muted"
                aria-hidden="true"
              />
              <input
                type="search"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
                placeholder="Search by name, SKU, barcode, or brand…"
                aria-label="Search products"
                className="block w-full rounded-lg border border-canvas-border bg-white py-2 pl-9 pr-3 text-sm text-charcoal placeholder:text-charcoal-muted/70 focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              />
            </div>

            <div className="md:col-span-3">
              <select
                value={categoryId}
                onChange={(e) => {
                  setCategoryId(e.target.value);
                  setPage(0);
                }}
                aria-label="Filter by category"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              >
                <option value="">All categories</option>
                {categoriesQuery.data?.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="md:col-span-2">
              <select
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value as 'all' | 'active' | 'inactive');
                  setPage(0);
                }}
                aria-label="Filter by status"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              >
                <option value="all">All statuses</option>
                <option value="active">Active</option>
                <option value="inactive">Inactive</option>
              </select>
            </div>

            <div className="md:col-span-2">
              <select
                value={`${sortBy}:${sortDir}`}
                onChange={(e) => {
                  const [field, dir] = e.target.value.split(':');
                  setSortBy(field);
                  setSortDir(dir as 'asc' | 'desc');
                  setPage(0);
                }}
                aria-label="Sort products"
                className="block w-full rounded-lg border border-canvas-border bg-white px-3 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
              >
                <option value="createdAt:desc">Newest first</option>
                <option value="name:asc">Name (A–Z)</option>
                <option value="name:desc">Name (Z–A)</option>
                <option value="sku:asc">SKU (A–Z)</option>
              </select>
            </div>
          </div>
        </Card>

        {(productsQuery.isError || actionError) && (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" aria-hidden="true" />
            <span>{actionError ?? extractApiError(productsQuery.error).message}</span>
          </div>
        )}

        {/* Table / States */}
        <Card className="overflow-hidden">
          {productsQuery.isLoading ? (
            <div className="flex flex-col items-center justify-center gap-3 py-16 text-charcoal-muted">
              <div className="h-7 w-7 animate-spin rounded-full border-2 border-canvas-border border-t-emerald" />
              <p className="text-sm font-medium">Loading products…</p>
            </div>
          ) : !data || data.content.length === 0 ? (
            <div className="p-6">
              <EmptyState
                icon={Package}
                title="No products found"
                description={
                  search || categoryId || statusFilter !== 'all'
                    ? 'Try adjusting your search query or filters.'
                    : 'Start building your catalog by creating your first product.'
                }
                badgeLabel={canCreate ? 'Ready to add' : 'Read-only access'}
                badgeTone={canCreate ? 'emerald' : 'neutral'}
              />
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full min-w-[760px] border-collapse text-left text-sm">
                  <thead>
                    <tr className="border-b border-canvas-border bg-canvas text-[11px] font-semibold uppercase tracking-wider text-charcoal-muted">
                      <th className="px-5 py-3">Product</th>
                      <th className="px-5 py-3">SKU / Barcode</th>
                      <th className="px-5 py-3">Category</th>
                      <th className="px-5 py-3">Type / UoM</th>
                      <th className="px-5 py-3">Status</th>
                      <th className="px-5 py-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-canvas-border">
                    {data.content.map((product) => (
                      <tr key={product.id} className="transition-colors hover:bg-canvas/70">
                        <td className="px-5 py-3.5">
                          <Link
                            to={`/products/${product.id}`}
                            className="font-semibold text-charcoal hover:text-emerald"
                          >
                            {product.name}
                          </Link>
                          {product.brand && (
                            <p className="text-xs text-charcoal-muted">{product.brand}</p>
                          )}
                        </td>
                        <td className="px-5 py-3.5 font-mono text-xs text-charcoal">
                          <div>{product.sku}</div>
                          {product.barcode && (
                            <div className="text-charcoal-muted">{product.barcode}</div>
                          )}
                        </td>
                        <td className="px-5 py-3.5 text-xs text-charcoal-secondary">
                          {product.categoryName}
                        </td>
                        <td className="px-5 py-3.5">
                          <div className="text-xs font-medium text-charcoal">{product.productType}</div>
                          <div className="text-[11px] text-charcoal-muted">{product.unitOfMeasure}</div>
                        </td>
                        <td className="px-5 py-3.5">
                          <Badge tone={product.active ? 'emerald' : 'neutral'}>
                            {product.active ? 'Active' : 'Inactive'}
                          </Badge>
                        </td>
                        <td className="px-5 py-3.5">
                          <div className="flex items-center justify-end gap-1.5">
                            <Link
                              to={`/products/${product.id}`}
                              title="View product"
                              className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-canvas hover:text-charcoal"
                            >
                              <Eye className="h-4 w-4" aria-hidden="true" />
                            </Link>
                            {canUpdate && (
                              <Link
                                to={`/products/${product.id}/edit`}
                                title="Edit product"
                                className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-emerald-soft hover:text-forest"
                              >
                                <Edit3 className="h-4 w-4" aria-hidden="true" />
                              </Link>
                            )}
                            {canDelete && product.active && (
                              <button
                                type="button"
                                title="Deactivate product"
                                disabled={deactivateMutation.isPending}
                                onClick={() => deactivateMutation.mutate(product.id)}
                                className="rounded-lg border border-canvas-border p-1.5 text-danger hover:bg-danger-soft disabled:opacity-50"
                              >
                                <Trash2 className="h-4 w-4" aria-hidden="true" />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {/* Pagination */}
              <div className="flex flex-col items-center justify-between gap-3 border-t border-canvas-border bg-canvas px-5 py-3 sm:flex-row">
                <p className="text-xs text-charcoal-muted">
                  Showing page <span className="font-semibold text-charcoal">{data.page + 1}</span> of{' '}
                  <span className="font-semibold text-charcoal">{Math.max(1, data.totalPages)}</span> ({data.totalElements} total)
                </p>
                <div className="flex items-center gap-2">
                  <Button
                    variant="secondary"
                    disabled={data.first}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="px-3 py-1.5 text-xs"
                  >
                    <ChevronLeft className="h-4 w-4" aria-hidden="true" />
                    Previous
                  </Button>
                  <Button
                    variant="secondary"
                    disabled={data.last}
                    onClick={() => setPage((p) => p + 1)}
                    className="px-3 py-1.5 text-xs"
                  >
                    Next
                    <ChevronRight className="h-4 w-4" aria-hidden="true" />
                  </Button>
                </div>
              </div>
            </>
          )}
        </Card>
      </div>
    </AppShell>
  );
}
