import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, Boxes, Lock } from 'lucide-react';
import { AuthLayout } from '../components/AuthLayout';
import { Button } from '../components/ui/Button';
import { useAuth } from '../context/AuthContext';
import { extractApiError } from '../api/client';

const loginSchema = z.object({
  email: z.string().trim().min(1, 'Email is required').email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export function LoginPage() {
  const { login, sessionExpired, clearSessionExpired } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [serverError, setServerError] = useState<string | null>(null);

  const from = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname || '/dashboard';

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  const onSubmit = async (values: LoginFormValues) => {
    setServerError(null);
    clearSessionExpired();
    try {
      await login(values);
      navigate(from, { replace: true });
    } catch (err) {
      const apiErr = extractApiError(err);
      setServerError(apiErr.message);
    }
  };

  return (
    <AuthLayout>
      {/* Mobile brand header */}
      <div className="mb-8 flex items-center gap-2.5 lg:hidden">
        <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-forest text-white">
          <Boxes className="h-5 w-5" aria-hidden="true" />
        </div>
        <div>
          <span className="block text-base font-semibold tracking-tight text-charcoal">StockFlow</span>
          <span className="block text-[11px] text-charcoal-muted">Smart Inventory Platform</span>
        </div>
      </div>

      <div className="rounded-card border border-canvas-border bg-white p-8 shadow-card">
        <div className="mb-6">
          <h2 className="text-2xl font-semibold tracking-tight text-charcoal">Sign in to StockFlow</h2>
          <p className="mt-1.5 text-sm text-charcoal-muted">
            Enter your authorized workspace credentials to access the console.
          </p>
        </div>

        {sessionExpired && (
          <div
            role="alert"
            className="mb-4 flex items-start gap-2.5 rounded-lg border border-warn-border bg-warn-soft p-3 text-sm text-warn-text"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-warn-text" aria-hidden="true" />
            <span>Your session has expired. Please sign in again.</span>
          </div>
        )}

        {serverError && (
          <div
            role="alert"
            className="mb-4 flex items-start gap-2.5 rounded-lg border border-danger-border bg-danger-soft p-3 text-sm text-danger-text"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-danger" aria-hidden="true" />
            <span>{serverError}</span>
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
          <div>
            <label htmlFor="email" className="block text-sm font-medium text-charcoal">
              Email address
            </label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              placeholder="name@company.com"
              {...register('email')}
              aria-invalid={Boolean(errors.email)}
              className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 text-sm text-charcoal placeholder:text-charcoal-muted/70 transition-colors focus:outline-none focus:ring-2 ${
                errors.email
                  ? 'border-danger focus:border-danger focus:ring-danger/20'
                  : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
              }`}
            />
            {errors.email && (
              <p className="mt-1 text-xs font-medium text-danger">{errors.email.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-charcoal">
              Password
            </label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              placeholder="Enter your password"
              {...register('password')}
              aria-invalid={Boolean(errors.password)}
              className={`mt-1.5 block w-full rounded-lg border bg-white px-3.5 py-2.5 text-sm text-charcoal placeholder:text-charcoal-muted/70 transition-colors focus:outline-none focus:ring-2 ${
                errors.password
                  ? 'border-danger focus:border-danger focus:ring-danger/20'
                  : 'border-canvas-border focus:border-emerald focus:ring-emerald/20'
              }`}
            />
            {errors.password && (
              <p className="mt-1 text-xs font-medium text-danger">{errors.password.message}</p>
            )}
          </div>

          <Button type="submit" variant="primary" loading={isSubmitting} className="mt-2 w-full">
            {!isSubmitting && <Lock className="h-4 w-4" aria-hidden="true" />}
            <span>{isSubmitting ? 'Signing in…' : 'Sign in'}</span>
          </Button>
        </form>

        <div className="mt-6 border-t border-canvas-border pt-4 text-center">
          <p className="text-xs text-charcoal-muted">
            Public registration is disabled. Contact your administrator for workspace access.
          </p>
        </div>
      </div>
    </AuthLayout>
  );
}
