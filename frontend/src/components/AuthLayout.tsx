import type { ReactNode } from 'react';
import { Boxes, CheckCircle2, ShieldCheck } from 'lucide-react';

const HIGHLIGHTS = [
  'Stateless JWT validation across Gateway and microservices',
  'Rotating HttpOnly refresh-token sessions with replay detection',
  'Role-based and permission-based access control foundation',
];

export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="grid min-h-screen grid-cols-1 bg-canvas lg:grid-cols-12">
      {/* Left deep forest green brand panel */}
      <aside className="hidden flex-col justify-between bg-forest p-12 text-white lg:col-span-5 lg:flex">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-emerald text-white shadow-sm">
            <Boxes className="h-6 w-6" aria-hidden="true" />
          </div>
          <div>
            <p className="text-lg font-semibold tracking-tight text-white">StockFlow</p>
            <p className="text-xs text-white/65">Smart Inventory &amp; Warehouse Platform</p>
          </div>
        </div>

        <div className="max-w-md space-y-6">
          <div className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-forest-light px-3 py-1 text-xs font-medium text-white/90">
            <ShieldCheck className="h-3.5 w-3.5 text-emerald" aria-hidden="true" />
            <span>Enterprise Operations Suite</span>
          </div>

          <h1 className="text-3xl font-semibold leading-tight tracking-tight text-white">
            Accurate inventory visibility, engineered for scale.
          </h1>

          <p className="text-sm leading-relaxed text-white/75">
            A disciplined Java microservices platform designed for auditable warehouse operations,
            supplier coordination, and real-time stock control.
          </p>

          <ul className="space-y-3 pt-2">
            {HIGHLIGHTS.map((item) => (
              <li key={item} className="flex items-start gap-2.5 text-xs leading-relaxed text-white/85">
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald" aria-hidden="true" />
                <span>{item}</span>
              </li>
            ))}
          </ul>
        </div>

        <div className="flex items-center justify-between border-t border-white/10 pt-5 text-xs text-white/55">
          <span>Milestone M1 · Identity &amp; Core</span>
          <span>Spring Boot · React</span>
        </div>
      </aside>

      {/* Right clean white form area */}
      <main className="flex flex-col items-center justify-center bg-canvas px-6 py-12 sm:px-10 lg:col-span-7 lg:bg-white">
        <div className="w-full max-w-md">{children}</div>
      </main>
    </div>
  );
}
