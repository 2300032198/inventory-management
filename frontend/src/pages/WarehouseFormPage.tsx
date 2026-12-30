import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowLeft } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/Card';
import { warehouseApi } from '../api/warehouseApi';
import { extractApiError } from '../api/client';
import type { WarehouseStatus } from '../types/warehouse';

const warehouseSchema = z.object({
  warehouseCode: z.string().trim().min(1, 'Warehouse code is required').max(32),
  name: z.string().trim().min(1, 'Warehouse name is required').max(200),
  description: z.string().max(1000).optional(),
  warehouseType: z.string().trim().min(1, 'Type is required').max(40),
  status: z.enum(['ACTIVE', 'INACTIVE', 'UNDER_MAINTENANCE', 'CLOSED']).optional(),
  addressLine1: z.string().trim().min(1, 'Address line 1 is required').max(255),
  addressLine2: z.string().max(255).optional(),
  city: z.string().trim().min(1, 'City is required').max(120),
  state: z.string().max(120).optional(),
  postalCode: z.string().max(40).optional(),
  countryCode: z.string().trim().length(2, 'Use 2-letter ISO country code'),
  timezone: z.string().trim().min(1, 'Timezone is required').max(64),
  contactName: z.string().max(150).optional(),
  contactEmail: z.string().optional(),
  contactPhone: z.string().max(50).optional(),
  totalCapacity: z.string().optional(),
  capacityUnit: z.string().max(32).optional(),
});

type WarehouseFormValues = z.infer<typeof warehouseSchema>;

export function WarehouseFormPage() {
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState<string | null>(null);

  const query = useQuery({
    queryKey: ['warehouse', id],
    queryFn: () => warehouseApi.getById(id!),
    enabled: isEdit,
  });

  const { register, handleSubmit, reset, formState: { errors } } = useForm<WarehouseFormValues>({
    resolver: zodResolver(warehouseSchema),
    defaultValues: {
      warehouseCode: '', name: '', warehouseType: 'DISTRIBUTION', status: 'ACTIVE',
      addressLine1: '', city: '', countryCode: 'US', timezone: 'UTC',
      totalCapacity: '', capacityUnit: 'PALLETS',
    },
  });

  useEffect(() => {
    if (query.data) {
      const w = query.data;
      reset({
        warehouseCode: w.warehouseCode, name: w.name, description: w.description ?? '',
        warehouseType: w.warehouseType, status: w.status, addressLine1: w.addressLine1,
        addressLine2: w.addressLine2 ?? '', city: w.city, state: w.state ?? '',
        postalCode: w.postalCode ?? '', countryCode: w.countryCode, timezone: w.timezone,
        contactName: w.contactName ?? '', contactEmail: w.contactEmail ?? '',
        contactPhone: w.contactPhone ?? '',
        totalCapacity: w.totalCapacity != null ? String(w.totalCapacity) : '',
        capacityUnit: w.capacityUnit ?? '',
      });
    }
  }, [query.data, reset]);

  const saveMutation = useMutation({
    mutationFn: (values: WarehouseFormValues) => {
      const payload = {
        ...values,
        countryCode: values.countryCode.toUpperCase(),
        status: values.status as WarehouseStatus,
        contactEmail: values.contactEmail?.trim() || undefined,
        totalCapacity: values.totalCapacity ? Number(values.totalCapacity) : null,
      };
      return isEdit ? warehouseApi.update(id!, payload) : warehouseApi.create(payload);
    },
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ['warehouses'] });
      queryClient.invalidateQueries({ queryKey: ['warehouse', saved.id] });
      navigate(`/warehouses/${saved.id}`, { replace: true });
    },
    onError: (err) => setServerError(extractApiError(err).message),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-4xl space-y-6">
        <div className="flex items-center gap-3">
          <Link to="/warehouses" className="rounded-lg border border-canvas-border bg-white p-2 text-charcoal-secondary hover:bg-canvas">
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">
              {isEdit ? 'Edit Warehouse' : 'Create Warehouse'}
            </h1>
            <p className="text-sm text-charcoal-muted">Configure site address, contact, and capacity metadata.</p>
          </div>
        </div>

        {serverError && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{serverError}</span>
          </div>
        )}

        <form onSubmit={handleSubmit((v) => { setServerError(null); saveMutation.mutate(v); })} noValidate>
          <Card>
            <CardHeader>
              <div>
                <CardTitle>Warehouse Site Configuration</CardTitle>
                <CardDescription>Configured capacity only — occupied inventory will come from InventoryService.</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="warehouseCode" className="block text-sm font-medium text-charcoal">Warehouse Code</label>
                <input id="warehouseCode" {...register('warehouseCode')} placeholder="WH01" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 font-mono text-sm uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.warehouseCode && <p className="mt-1 text-xs font-medium text-danger">{errors.warehouseCode.message}</p>}
              </div>
              <div>
                <label htmlFor="name" className="block text-sm font-medium text-charcoal">Name</label>
                <input id="name" {...register('name')} placeholder="Central Distribution Center" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.name && <p className="mt-1 text-xs font-medium text-danger">{errors.name.message}</p>}
              </div>
              <div>
                <label htmlFor="warehouseType" className="block text-sm font-medium text-charcoal">Warehouse Type</label>
                <input id="warehouseType" {...register('warehouseType')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="timezone" className="block text-sm font-medium text-charcoal">Timezone</label>
                <input id="timezone" {...register('timezone')} placeholder="UTC" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div className="sm:col-span-2">
                <label htmlFor="addressLine1" className="block text-sm font-medium text-charcoal">Address Line 1</label>
                <input id="addressLine1" {...register('addressLine1')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.addressLine1 && <p className="mt-1 text-xs font-medium text-danger">{errors.addressLine1.message}</p>}
              </div>
              <div>
                <label htmlFor="city" className="block text-sm font-medium text-charcoal">City</label>
                <input id="city" {...register('city')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.city && <p className="mt-1 text-xs font-medium text-danger">{errors.city.message}</p>}
              </div>
              <div>
                <label htmlFor="countryCode" className="block text-sm font-medium text-charcoal">Country Code (ISO)</label>
                <input id="countryCode" maxLength={2} {...register('countryCode')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.countryCode && <p className="mt-1 text-xs font-medium text-danger">{errors.countryCode.message}</p>}
              </div>
              <div>
                <label htmlFor="totalCapacity" className="block text-sm font-medium text-charcoal">Configured Capacity</label>
                <input id="totalCapacity" type="number" step="0.01" min={0} {...register('totalCapacity')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="capacityUnit" className="block text-sm font-medium text-charcoal">Capacity Unit</label>
                <input id="capacityUnit" {...register('capacityUnit')} placeholder="PALLETS, SQFT, CBM" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div className="flex items-center justify-end gap-3 border-t border-canvas-border pt-4 sm:col-span-2">
                <Link to="/warehouses"><Button type="button" variant="secondary">Cancel</Button></Link>
                <Button type="submit" variant="primary" loading={saveMutation.isPending}>
                  {isEdit ? 'Save Changes' : 'Create Warehouse'}
                </Button>
              </div>
            </CardContent>
          </Card>
        </form>
      </div>
    </AppShell>
  );
}
