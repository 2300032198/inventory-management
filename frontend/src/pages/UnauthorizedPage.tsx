import { Link } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';

export function UnauthorizedPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-canvas px-6 text-center">
      <div className="rounded-card border border-canvas-border bg-white p-10 shadow-card">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-danger-soft text-danger">
          <ShieldAlert className="h-7 w-7" aria-hidden="true" />
        </div>
        <h1 className="mt-5 text-2xl font-semibold tracking-tight text-charcoal">Access denied</h1>
        <p className="mt-2 max-w-sm text-sm text-charcoal-muted">
          Your account does not have the required role or permission to view this page.
        </p>
        <Link
          to="/dashboard"
          className="mt-6 inline-flex items-center justify-center rounded-lg bg-emerald px-5 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-emerald-hover"
        >
          Return to Dashboard
        </Link>
      </div>
    </div>
  );
}
