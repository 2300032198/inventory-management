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
import { supplierApi } from '../api/supplierApi';
import { extractApiError } from '../api/client';
import type { SupplierStatus } from '../types/supplier';

const supplierSchema = z.object({
  supplierCode: z.string().trim().min(1, 'Supplier code is required').max(64),
  legalName: z.string().trim().min(1, 'Legal name is required').max(200),
  displayName: z.string().trim().min(1, 'Display name is required').max(200),
  description: z.string().max(1000).optional(),
  email: z.string().trim().email('Valid email is required'),
  phone: z.string().max(50).optional(),
  website: z.string().max(300).optional(),
  taxIdentifier: z.string().max(100).optional(),
  registrationIdentifier: z.string().max(100).optional(),
  paymentTerms: z.string().max(100).optional(),
  currency: z.string().trim().length(3, 'Use 3-letter ISO currency code'),
  leadTimeDays: z.string().optional(),
  status: z.enum(['UNDER_REVIEW', 'ACTIVE', 'SUSPENDED', 'INACTIVE']).optional(),
  notes: z.string().max(2000).optional(),
});

type SupplierFormValues = z.infer<typeof supplierSchema>;

export function SupplierFormPage() {
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState<string | null>(null);

  const supplierQuery = useQuery({
    queryKey: ['supplier', id],
    queryFn: () => supplierApi.getById(id!),
    enabled: isEdit,
  });

  const { register, handleSubmit, reset, formState: { errors } } = useForm<SupplierFormValues>({
    resolver: zodResolver(supplierSchema),
    defaultValues: {
      supplierCode: '', legalName: '', displayName: '', email: '', currency: 'USD',
      paymentTerms: 'NET 30', status: 'UNDER_REVIEW', leadTimeDays: '',
    },
  });

  useEffect(() => {
    if (supplierQuery.data) {
      const s = supplierQuery.data;
      reset({
        supplierCode: s.supplierCode, legalName: s.legalName, displayName: s.displayName,
        description: s.description ?? '', email: s.email, phone: s.phone ?? '',
        website: s.website ?? '', taxIdentifier: s.taxIdentifier ?? '',
        registrationIdentifier: s.registrationIdentifier ?? '', paymentTerms: s.paymentTerms ?? '',
        currency: s.currency, leadTimeDays: s.leadTimeDays != null ? String(s.leadTimeDays) : '',
        status: s.status, notes: s.notes ?? '',
      });
    }
  }, [supplierQuery.data, reset]);

  const saveMutation = useMutation({
    mutationFn: (values: SupplierFormValues) => {
      const payload = {
        ...values,
        currency: values.currency.toUpperCase(),
        status: values.status as SupplierStatus,
        leadTimeDays: values.leadTimeDays ? Number(values.leadTimeDays) : null,
      };
      return isEdit ? supplierApi.update(id!, payload) : supplierApi.create(payload);
    },
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ['suppliers'] });
      queryClient.invalidateQueries({ queryKey: ['supplier', saved.id] });
      navigate(`/suppliers/${saved.id}`, { replace: true });
    },
    onError: (err) => setServerError(extractApiError(err).message),
  });

  return (
    <AppShell>
      <div className="mx-auto max-w-4xl space-y-6">
        <div className="flex items-center gap-3">
          <Link to="/suppliers" className="rounded-lg border border-canvas-border bg-white p-2 text-charcoal-secondary hover:bg-canvas">
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-2xl font-semibold tracking-tight text-charcoal">
              {isEdit ? 'Edit Supplier' : 'Create Supplier'}
            </h1>
            <p className="text-sm text-charcoal-muted">Vendor master record and procurement terms.</p>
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
                <CardTitle>Supplier Information</CardTitle>
                <CardDescription>Business identifiers are optional and validated without country lock-in.</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="supplierCode" className="block text-sm font-medium text-charcoal">Supplier Code</label>
                <input id="supplierCode" {...register('supplierCode')} placeholder="SUP-001" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 font-mono text-sm uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.supplierCode && <p className="mt-1 text-xs font-medium text-danger">{errors.supplierCode.message}</p>}
              </div>
              <div>
                <label htmlFor="status" className="block text-sm font-medium text-charcoal">Status</label>
                <select id="status" {...register('status')} className="mt-1.5 block w-full rounded-lg border border-canvas-border bg-white px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20">
                  <option value="UNDER_REVIEW">Under Review</option>
                  <option value="ACTIVE">Active</option>
                  <option value="SUSPENDED">Suspended</option>
                  <option value="INACTIVE">Inactive</option>
                </select>
              </div>
              <div>
                <label htmlFor="displayName" className="block text-sm font-medium text-charcoal">Display Name</label>
                <input id="displayName" {...register('displayName')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.displayName && <p className="mt-1 text-xs font-medium text-danger">{errors.displayName.message}</p>}
              </div>
              <div>
                <label htmlFor="legalName" className="block text-sm font-medium text-charcoal">Legal Name</label>
                <input id="legalName" {...register('legalName')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.legalName && <p className="mt-1 text-xs font-medium text-danger">{errors.legalName.message}</p>}
              </div>
              <div>
                <label htmlFor="email" className="block text-sm font-medium text-charcoal">Email</label>
                <input id="email" type="email" {...register('email')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.email && <p className="mt-1 text-xs font-medium text-danger">{errors.email.message}</p>}
              </div>
              <div>
                <label htmlFor="phone" className="block text-sm font-medium text-charcoal">Phone</label>
                <input id="phone" {...register('phone')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="currency" className="block text-sm font-medium text-charcoal">Currency (ISO)</label>
                <input id="currency" maxLength={3} {...register('currency')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm uppercase focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
                {errors.currency && <p className="mt-1 text-xs font-medium text-danger">{errors.currency.message}</p>}
              </div>
              <div>
                <label htmlFor="leadTimeDays" className="block text-sm font-medium text-charcoal">Lead Time (days)</label>
                <input id="leadTimeDays" type="number" min={0} {...register('leadTimeDays')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="paymentTerms" className="block text-sm font-medium text-charcoal">Payment Terms</label>
                <input id="paymentTerms" {...register('paymentTerms')} placeholder="NET 30" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="taxIdentifier" className="block text-sm font-medium text-charcoal">Tax Identifier</label>
                <input id="taxIdentifier" {...register('taxIdentifier')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="registrationIdentifier" className="block text-sm font-medium text-charcoal">Registration Identifier</label>
                <input id="registrationIdentifier" {...register('registrationIdentifier')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div>
                <label htmlFor="website" className="block text-sm font-medium text-charcoal">Website</label>
                <input id="website" {...register('website')} placeholder="https://" className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div className="sm:col-span-2">
                <label htmlFor="notes" className="block text-sm font-medium text-charcoal">Notes</label>
                <textarea id="notes" rows={3} {...register('notes')} className="mt-1.5 block w-full rounded-lg border border-canvas-border px-3.5 py-2 text-sm focus:border-emerald focus:outline-none focus:ring-2 focus:ring-emerald/20" />
              </div>
              <div className="flex items-center justify-end gap-3 border-t border-canvas-border pt-4 sm:col-span-2">
                <Link to="/suppliers"><Button type="button" variant="secondary">Cancel</Button></Link>
                <Button type="submit" variant="primary" loading={saveMutation.isPending}>
                  {isEdit ? 'Save Changes' : 'Create Supplier'}
                </Button>
              </div>
            </CardContent>
          </Card>
        </form>
      </div>
    </AppShell>
  );
}
