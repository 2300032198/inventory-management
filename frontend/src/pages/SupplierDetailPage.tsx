import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, ArrowLeft, Edit3, MapPin, Package, Plus, UserCheck } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { Badge, type BadgeTone } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card';
import { EmptyState } from '../components/ui/EmptyState';
import { supplierApi } from '../api/supplierApi';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { SupplierStatus } from '../types/supplier';

const STATUS_TONE: Record<SupplierStatus, BadgeTone> = {
  ACTIVE: 'emerald',
  UNDER_REVIEW: 'warning',
  SUSPENDED: 'danger',
  INACTIVE: 'neutral',
};

export function SupplierDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { hasRole, hasPermission } = useAuth();

  const canUpdate = hasRole('ROLE_ADMIN') || hasPermission('SUPPLIERS_UPDATE');
  const canManageContacts = hasRole('ROLE_ADMIN') || hasPermission('SUPPLIERS_MANAGE_CONTACTS');
  const canManageProducts = hasRole('ROLE_ADMIN') || hasPermission('SUPPLIERS_MANAGE_PRODUCTS');

  const [contactForm, setContactForm] = useState({ name: '', email: '', phone: '', designation: '', primaryContact: false });
  const [addressForm, setAddressForm] = useState({ addressType: 'REGISTERED', addressLine1: '', city: '', countryCode: 'US', primary: false });
  const [productForm, setProductForm] = useState({ productId: '', supplierSku: '', unitPrice: '0', currency: 'USD', minimumOrderQuantity: '1', preferredSupplier: false });
  const [error, setError] = useState<string | null>(null);

  const query = useQuery({
    queryKey: ['supplier', id],
    queryFn: () => supplierApi.getById(id!),
    enabled: Boolean(id),
  });

  const addContact = useMutation({
    mutationFn: () => supplierApi.addContact(id!, contactForm),
    onSuccess: () => {
      setError(null);
      setContactForm({ name: '', email: '', phone: '', designation: '', primaryContact: false });
      queryClient.invalidateQueries({ queryKey: ['supplier', id] });
    },
    onError: (err) => setError(extractApiError(err).message),
  });

  const addAddress = useMutation({
    mutationFn: () => supplierApi.addAddress(id!, addressForm),
    onSuccess: () => {
      setError(null);
      setAddressForm({ addressType: 'REGISTERED', addressLine1: '', city: '', countryCode: 'US', primary: false });
      queryClient.invalidateQueries({ queryKey: ['supplier', id] });
    },
    onError: (err) => setError(extractApiError(err).message),
  });

  const linkProduct = useMutation({
    mutationFn: () =>
      supplierApi.linkProduct(id!, {
        productId: productForm.productId,
        supplierSku: productForm.supplierSku || undefined,
        unitPrice: Number(productForm.unitPrice),
        currency: productForm.currency.toUpperCase(),
        minimumOrderQuantity: Number(productForm.minimumOrderQuantity),
        preferredSupplier: productForm.preferredSupplier,
      }),
    onSuccess: () => {
      setError(null);
      setProductForm({ productId: '', supplierSku: '', unitPrice: '0', currency: 'USD', minimumOrderQuantity: '1', preferredSupplier: false });
      queryClient.invalidateQueries({ queryKey: ['supplier', id] });
    },
    onError: (err) => setError(extractApiError(err).message),
  });

  const s = query.data;

  return (
    <AppShell>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-3">
            <Link to="/suppliers" className="rounded-lg border border-canvas-border bg-white p-2 text-charcoal-secondary hover:bg-canvas">
              <ArrowLeft className="h-4 w-4" />
            </Link>
            <div>
              <h1 className="text-2xl font-semibold tracking-tight text-charcoal">{s?.displayName ?? 'Supplier Details'}</h1>
              {s && <p className="font-mono text-xs text-charcoal-muted">Code: {s.supplierCode}</p>}
            </div>
          </div>
          {s && canUpdate && (
            <Button variant="secondary" onClick={() => navigate(`/suppliers/${s.id}/edit`)}>
              <Edit3 className="h-4 w-4" /> Edit Supplier
            </Button>
          )}
        </div>

        {(error || query.isError) && (
          <div role="alert" className="flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3.5 text-sm text-danger-text">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <span>{error ?? extractApiError(query.error).message}</span>
          </div>
        )}

        {query.isLoading || !s ? (
          <Card className="py-16 text-center text-sm text-charcoal-muted">Loading supplier…</Card>
        ) : (
          <>
            <Card>
              <CardHeader>
                <CardTitle>Overview &amp; Procurement Status</CardTitle>
                <div className="flex items-center gap-2">
                  <Badge tone={STATUS_TONE[s.status]}>{s.status.replace('_', ' ')}</Badge>
                  <Badge tone={s.eligibleForProcurement ? 'emerald' : 'danger'}>
                    {s.eligibleForProcurement ? 'Procurement Eligible' : 'Not Eligible'}
                  </Badge>
                </div>
              </CardHeader>
              <CardContent className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div><p className="text-[11px] uppercase text-charcoal-muted">Legal Name</p><p className="mt-0.5 text-sm font-semibold text-charcoal">{s.legalName}</p></div>
                <div><p className="text-[11px] uppercase text-charcoal-muted">Email</p><p className="mt-0.5 text-sm font-semibold text-charcoal">{s.email}</p></div>
                <div><p className="text-[11px] uppercase text-charcoal-muted">Currency / Terms</p><p className="mt-0.5 text-sm font-semibold text-charcoal">{s.currency} · {s.paymentTerms || '—'}</p></div>
              </CardContent>
            </Card>

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              {/* Contacts */}
              <Card>
                <CardHeader>
                  <div className="flex items-center gap-2"><UserCheck className="h-4 w-4 text-forest" /><CardTitle>Contacts</CardTitle></div>
                  <Badge tone="forest">{s.contacts.length}</Badge>
                </CardHeader>
                <CardContent className="space-y-4">
                  {s.contacts.length === 0 ? (
                    <EmptyState icon={UserCheck} title="No contacts yet" description="Add primary and billing contacts for this supplier." />
                  ) : (
                    <ul className="space-y-2">
                      {s.contacts.map((c) => (
                        <li key={c.id} className="flex items-center justify-between rounded-lg border border-canvas-border bg-canvas px-3.5 py-2.5 text-xs">
                          <div>
                            <p className="font-semibold text-charcoal">{c.name} {c.designation ? `· ${c.designation}` : ''}</p>
                            <p className="text-charcoal-muted">{c.email}</p>
                          </div>
                          {c.primaryContact && <Badge tone="emerald">Primary</Badge>}
                        </li>
                      ))}
                    </ul>
                  )}
                  {canManageContacts && (
                    <div className="grid grid-cols-1 gap-2 border-t border-canvas-border pt-3 sm:grid-cols-2">
                      <input value={contactForm.name} onChange={(e) => setContactForm({ ...contactForm, name: e.target.value })} placeholder="Contact name" className="rounded-lg border border-canvas-border px-3 py-1.5 text-xs" />
                      <input value={contactForm.email} onChange={(e) => setContactForm({ ...contactForm, email: e.target.value })} placeholder="Email" className="rounded-lg border border-canvas-border px-3 py-1.5 text-xs" />
                      <label className="flex items-center gap-2 text-xs text-charcoal"><input type="checkbox" checked={contactForm.primaryContact} onChange={(e) => setContactForm({ ...contactForm, primaryContact: e.target.checked })} /> Primary contact</label>
                      <Button variant="primary" className="px-3 py-1.5 text-xs" onClick={() => addContact.mutate()} loading={addContact.isPending}><Plus className="h-3.5 w-3.5" /> Add Contact</Button>
                    </div>
                  )}
                </CardContent>
              </Card>

              {/* Addresses */}
              <Card>
                <CardHeader>
                  <div className="flex items-center gap-2"><MapPin className="h-4 w-4 text-forest" /><CardTitle>Addresses</CardTitle></div>
                  <Badge tone="forest">{s.addresses.length}</Badge>
                </CardHeader>
                <CardContent className="space-y-4">
                  {s.addresses.length === 0 ? (
                    <EmptyState icon={MapPin} title="No addresses yet" description="Add registered, billing, or shipping locations." />
                  ) : (
                    <ul className="space-y-2">
                      {s.addresses.map((a) => (
                        <li key={a.id} className="flex items-center justify-between rounded-lg border border-canvas-border bg-canvas px-3.5 py-2.5 text-xs">
                          <div>
                            <p className="font-semibold text-charcoal">{a.addressLine1}, {a.city} ({a.countryCode})</p>
                            <p className="text-charcoal-muted">{a.addressType}</p>
                          </div>
                          {a.primary && <Badge tone="emerald">Primary</Badge>}
                        </li>
                      ))}
                    </ul>
                  )}
                  {canManageContacts && (
                    <div className="grid grid-cols-1 gap-2 border-t border-canvas-border pt-3 sm:grid-cols-2">
                      <input value={addressForm.addressLine1} onChange={(e) => setAddressForm({ ...addressForm, addressLine1: e.target.value })} placeholder="Address line 1" className="rounded-lg border border-canvas-border px-3 py-1.5 text-xs" />
                      <input value={addressForm.city} onChange={(e) => setAddressForm({ ...addressForm, city: e.target.value })} placeholder="City" className="rounded-lg border border-canvas-border px-3 py-1.5 text-xs" />
                      <input value={addressForm.countryCode} maxLength={2} onChange={(e) => setAddressForm({ ...addressForm, countryCode: e.target.value.toUpperCase() })} placeholder="US" className="rounded-lg border border-canvas-border px-3 py-1.5 text-xs uppercase" />
                      <Button variant="primary" className="px-3 py-1.5 text-xs" onClick={() => addAddress.mutate()} loading={addAddress.isPending}><Plus className="h-3.5 w-3.5" /> Add Address</Button>
                    </div>
                  )}
                </CardContent>
              </Card>
            </div>

            {/* Associated Products */}
            <Card>
              <CardHeader>
                <div className="flex items-center gap-2"><Package className="h-4 w-4 text-forest" /><CardTitle>Associated Products</CardTitle></div>
                <Badge tone="forest">{s.products.length} linked</Badge>
              </CardHeader>
              <CardContent className="space-y-4">
                {s.products.length === 0 ? (
                  <EmptyState icon={Package} title="No products linked" description="Link external ProductService IDs to manage pricing and preferred suppliers." />
                ) : (
                  <ul className="space-y-2">
                    {s.products.map((p) => (
                      <li key={p.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-canvas-border bg-canvas px-4 py-2.5 text-xs">
                        <div>
                          <span className="font-mono font-semibold text-charcoal">{p.productId}</span>
                          {p.supplierSku && <span className="ml-2 text-charcoal-muted">Vendor SKU: {p.supplierSku}</span>}
                        </div>
                        <div className="flex items-center gap-2">
                          <span className="font-semibold text-charcoal">{p.currency} {p.unitPrice} (MOQ {p.minimumOrderQuantity})</span>
                          {p.preferredSupplier && <Badge tone="emerald">Preferred</Badge>}
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
                {canManageProducts && (
                  <div className="grid grid-cols-1 gap-2 border-t border-canvas-border pt-3 sm:grid-cols-5">
                    <input value={productForm.productId} onChange={(e) => setProductForm({ ...productForm, productId: e.target.value })} placeholder="Product UUID" className="rounded-lg border border-canvas-border px-3 py-1.5 font-mono text-xs sm:col-span-2" />
                    <input value={productForm.unitPrice} type="number" step="0.01" onChange={(e) => setProductForm({ ...productForm, unitPrice: e.target.value })} placeholder="Unit price" className="rounded-lg border border-canvas-border px-3 py-1.5 text-xs" />
                    <label className="flex items-center gap-2 text-xs text-charcoal"><input type="checkbox" checked={productForm.preferredSupplier} onChange={(e) => setProductForm({ ...productForm, preferredSupplier: e.target.checked })} /> Preferred</label>
                    <Button variant="primary" className="px-3 py-1.5 text-xs" onClick={() => linkProduct.mutate()} loading={linkProduct.isPending}><Plus className="h-3.5 w-3.5" /> Link Product</Button>
                  </div>
                )}
              </CardContent>
            </Card>
          </>
        )}
      </div>
    </AppShell>
  );
}
