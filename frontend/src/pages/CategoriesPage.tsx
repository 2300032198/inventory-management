import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { AlertCircle, ChevronRight, Edit3, FolderTree, Plus, Trash2 } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { categoryApi } from '../api/productApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { Category, CategoryTreeNode } from '../types/product';

const categorySchema = z.object({
  name: z.string().trim().min(1, 'Category name is required').max(120),
  slug: z.string().max(140).optional(),
  description: z.string().max(500).optional(),
  parentCategoryId: z.string().optional(),
});

type CategoryFormValues = z.infer<typeof categorySchema>;

function TreeBranch({
  node,
  depth = 0,
  canManage,
  onEdit,
  onDeactivate,
}: {
  node: CategoryTreeNode;
  depth?: number;
  canManage: boolean;
  onEdit: (id: string) => void;
  onDeactivate: (id: string) => void;
}) {
  return (
    <li>
      <div
        className="flex items-center justify-between gap-3 rounded-lg border border-canvas-border bg-white px-3.5 py-2.5 transition-colors hover:bg-canvas"
        style={{ marginLeft: `${depth * 20}px` }}
      >
        <div className="flex min-w-0 items-center gap-2">
          {depth > 0 && <ChevronRight className="h-3.5 w-3.5 shrink-0 text-charcoal-muted" aria-hidden="true" />}
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold text-charcoal">{node.name}</p>
            <p className="truncate font-mono text-[11px] text-charcoal-muted">/{node.slug}</p>
          </div>
          <Badge tone={node.active ? 'emerald' : 'neutral'}>{node.active ? 'Active' : 'Inactive'}</Badge>
        </div>

        {canManage && (
          <div className="flex shrink-0 items-center gap-1.5">
            <button
              type="button"
              onClick={() => onEdit(node.id)}
              title="Edit category"
              className="rounded-lg border border-canvas-border p-1.5 text-charcoal-secondary hover:bg-emerald-soft hover:text-forest"
            >
              <Edit3 className="h-3.5 w-3.5" aria-hidden="true" />
            </button>
            {node.active && (
              <button
                type="button"
                onClick={() => onDeactivate(node.id)}
                title="Deactivate category"
                className="rounded-lg border border-canvas-border p-1.5 text-danger hover:bg-danger-soft"
              >
                <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
              </button>
            )}
          </div>
        )}
      </div>

      {node.children.length > 0 && (
        <ul className="mt-2 space-y-2">
          {node.children.map((child) => (
            <TreeBranch
              key={child.id}
              node={child}
              depth={depth + 1}
              canManage={canManage}
              onEdit={onEdit}
              onDeactivate={onDeactivate}
            />
          ))}
        </ul>
      )}
    </li>
  );
}

export function CategoriesPage() {
  const { hasRole, hasPermission } = useAuth();
  const queryClient = useQueryClient();
  const canManage = hasRole('ROLE_ADMIN') || hasPermission('CATEGORIES_MANAGE');

  const [editing, setEditing] = useState<Category | null>(null);
  const [serverError, setServerError] = useState<string | null>(null);

  const listQuery = useQuery({
    queryKey: ['categories', 'all'],
    queryFn: () => categoryApi.list(),
  });

  const hierarchyQuery = useQuery({
    queryKey: ['categories', 'hierarchy'],
    queryFn: () => categoryApi.getHierarchy(),
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CategoryFormValues>({
    resolver: zodResolver(categorySchema),
    defaultValues: { name: '', slug: '', description: '', parentCategoryId: '' },
  });

  const saveMutation = useMutation({
    mutationFn: (values: CategoryFormValues) => {
      const payload = {
        name: values.name,
        slug: values.slug?.trim() || undefined,
        description: values.description?.trim() || undefined,
        parentCategoryId: values.parentCategoryId || undefined,
      };
      return editing ? categoryApi.update(editing.id, payload) : categoryApi.create(payload);
    },
    onSuccess: () => {
      setServerError(null);
      setEditing(null);
      reset({ name: '', slug: '', description: '', parentCategoryId: '' });
      queryClient.invalidateQueries({ queryKey: ['categories'] });
    },
    onError: (err) => setServerError(extractApiError(err).message),
  });

  const deactivateMutation = useMutation({
    mutationFn: (id: string) => categoryApi.deactivate(id),
    onSuccess: () => {
      setServerError(null);
      queryClient.invalidateQueries({ queryKey: ['categories'] });
    },
    onError: (err) => setServerError(extractApiError(err).message),
  });

  const startEdit = (id: string) => {
    const found = listQuery.data?.find((c) => c.id === id);
    if (!found) return;
    setEditing(found);
    setServerError(null);
    reset({
      name: found.name,
      slug: found.slug,
      description: found.description ?? '',
      parentCategoryId: found.parentCategoryId ?? '',
    });
  };

  return (
    <AppShell>
      <div className="mx-auto max-w-7xl space-y-6">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-charcoal">Categories</h1>
          <p className="mt-1 text-sm text-charcoal-muted">
            Organize products into a clean, circular-safe category hierarchy.
          </p>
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

        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* Hierarchy View */}
          <Card className={canManage ? 'lg:col-span-7' : 'lg:col-span-12'}>
            <CardHeader>
              <div>
                <CardTitle>Category Hierarchy</CardTitle>
                <CardDescription>Parent and child categories synced from product-service.</CardDescription>
              </div>
              <Badge tone="forest">{listQuery.data?.length ?? 0} total</Badge>
            </CardHeader>
            <CardContent>
              {hierarchyQuery.isLoading ? (
                <div className="flex flex-col items-center gap-3 py-12 text-charcoal-muted">
                  <div className="h-6 w-6 animate-spin rounded-full border-2 border-canvas-border border-t-emerald" />
                  <p className="text-sm">Loading categories…</p>
                </div>
              ) : !hierarchyQuery.data || hierarchyQuery.data.length === 0 ? (
                <EmptyState
                  icon={FolderTree}
                  title="No categories yet"
                  description="Create your first top-level category to begin organizing products."
                />
              ) : (
                <ul className="space-y-2">
                  {hierarchyQuery.data.map((node) => (
                    <TreeBranch
                      key={node.id}
                      node={node}
                      canManage={canManage}
                      onEdit={startEdit}
                      onDeactivate={(id) => deactivateMutation.mutate(id)}
                    />
                  ))}
                </ul>
              )}
            </CardContent>
          </Card>

          {/* Create / Edit Form */}
          {canManage && (
            <Card className="h-fit lg:col-span-5">
              <CardHeader>
                <div>
                  <CardTitle>{editing ? 'Edit Category' : 'New Category'}</CardTitle>
                  <CardDescription>
                    {editing ? `Updating ${editing.name}` : 'Add a root or nested category.'}
                  </CardDescription>
                </div>
              </CardHeader>
              <CardContent>
                <form
                  onSubmit={handleSubmit((values) => {
                    setServerError(null);
                    saveMutation.mutate(values);
                  })}
                  noValidate
                  className="space-y-4"
                >
                  <div>
                    <label htmlFor="cat-name" className="block text-sm font-medium text-charcoal">
                      Name
                    </label>
                    <input
                      id="cat-name"
                      {...register('name')}
                      placeholder="e.g., Barcode Scanners"
                      className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2 text-sm text-charcoal focus:outline-none focus:ring-2 ${
                        errors.name ? 'border-danger focus:ring-danger/20' : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
                      }`}
                    />
                    {errors.name && <p className="mt-1 text-xs font-medium text-danger">{errors.name.message}</p>}
                  </div>

                  <div>
                    <label htmlFor="cat-slug" className="block text-sm font-medium text-charcoal">
                      Slug <span className="text-xs text-charcoal-muted">(auto-generated if blank)</span>
                    </label>
                    <input
                      id="cat-slug"
                      {...register('slug')}
                      placeholder="barcode-scanners"
                      className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2 font-mono text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                    />
                  </div>

                  <div>
                    <label htmlFor="cat-parent" className="block text-sm font-medium text-charcoal">
                      Parent Category
                    </label>
                    <select
                      id="cat-parent"
                      {...register('parentCategoryId')}
                      className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                    >
                      <option value="">None (top-level)</option>
                      {listQuery.data
                        ?.filter((c) => !editing || c.id !== editing.id)
                        .map((cat) => (
                          <option key={cat.id} value={cat.id}>
                            {cat.name}
                          </option>
                        ))}
                    </select>
                  </div>

                  <div>
                    <label htmlFor="cat-desc" className="block text-sm font-medium text-charcoal">
                      Description
                    </label>
                    <textarea
                      id="cat-desc"
                      rows={2}
                      {...register('description')}
                      className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2 text-sm text-charcoal focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20"
                    />
                  </div>

                  <div className="flex items-center justify-end gap-2 pt-2">
                    {editing && (
                      <Button
                        type="button"
                        variant="secondary"
                        onClick={() => {
                          setEditing(null);
                          reset({ name: '', slug: '', description: '', parentCategoryId: '' });
                        }}
                      >
                        Cancel
                      </Button>
                    )}
                    <Button type="submit" variant="primary" loading={saveMutation.isPending}>
                      <Plus className="h-4 w-4" aria-hidden="true" />
                      {editing ? 'Update Category' : 'Create Category'}
                    </Button>
                  </div>
                </form>
              </CardContent>
            </Card>
          )}
        </div>
      </div>
    </AppShell>
  );
}
