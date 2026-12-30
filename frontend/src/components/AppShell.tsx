import { useState, type ReactNode } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  Bell,
  Boxes,
  ChevronLeft,
  ChevronRight,
  ClipboardCheck,
  ClipboardList,
  FolderTree,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  ShieldCheck,
  SlidersHorizontal,
  Truck,
  UserCheck,
  Warehouse,
  X,
  ArrowLeftRight,
  Activity,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { Badge } from './ui/Badge';
import { NotificationBellDropdown } from './NotificationBellDropdown';

interface NavItem {
  label: string;
  to: string;
  icon: typeof LayoutDashboard;
  enabled: boolean;
  section: 'core' | 'operations' | 'admin';
  badge?: string;
}

const NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', to: '/dashboard', icon: LayoutDashboard, enabled: true, section: 'core' },
  { label: 'Products', to: '/products', icon: Package, enabled: true, section: 'operations' },
  { label: 'Categories', to: '/categories', icon: FolderTree, enabled: true, section: 'operations' },
  { label: 'Suppliers', to: '/suppliers', icon: Truck, enabled: true, section: 'operations' },
  { label: 'Warehouses', to: '/warehouses', icon: Warehouse, enabled: true, section: 'operations' },
  { label: 'Inventory Balances', to: '/inventory/balances', icon: Boxes, enabled: true, section: 'operations' },
  { label: 'Stock Ledger', to: '/inventory/ledger', icon: Activity, enabled: true, section: 'operations' },
  { label: 'Reservations', to: '/inventory/reservations', icon: ClipboardCheck, enabled: true, section: 'operations' },
  { label: 'Transfers', to: '/inventory/transfers', icon: ArrowLeftRight, enabled: true, section: 'operations' },
  { label: 'Reconciliation', to: '/inventory/reconciliation', icon: SlidersHorizontal, enabled: true, section: 'admin' },
  { label: 'Procurement', to: '/procurement', icon: ClipboardList, enabled: true, section: 'operations' },
  { label: 'Approval Inbox', to: '/procurement/approvals', icon: ShieldCheck, enabled: true, section: 'operations' },
  { label: 'Purchase Orders', to: '/procurement/purchase-orders', icon: ClipboardList, enabled: true, section: 'operations' },
  { label: 'Goods Receiving', to: '/procurement/grns', icon: ClipboardCheck, enabled: true, section: 'operations' },
  { label: 'Notifications', to: '/notifications', icon: Bell, enabled: true, section: 'admin' },
  { label: 'Users & Access', to: '/users', icon: UserCheck, enabled: false, section: 'admin', badge: 'Soon' },
];

const SECTIONS: { key: NavItem['section']; label: string }[] = [
  { key: 'core', label: 'Overview' },
  { key: 'operations', label: 'Operations' },
  { key: 'admin', label: 'Administration' },
];

export function AppShell({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);

  const handleLogout = async () => {
    setMenuOpen(false);
    await logout();
    navigate('/login', { replace: true });
  };

  const fullName = user ? `${user.firstName} ${user.lastName}` : 'User';
  const initials = user
    ? `${user.firstName.charAt(0)}${user.lastName.charAt(0)}`.toUpperCase()
    : 'SF';

  const renderSidebar = (isCompact: boolean) => (
    <div className="flex h-full flex-col bg-forest text-white">
      {/* Brand header */}
      <div
        className={`flex h-16 items-center border-b border-white/10 ${
          isCompact ? 'justify-center px-2' : 'justify-between px-5'
        }`}
      >
        <Link to="/dashboard" className="flex items-center gap-2.5 overflow-hidden">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-emerald text-white shadow-sm">
            <Boxes className="h-5 w-5" aria-hidden="true" />
          </div>
          {!isCompact && (
            <div className="min-w-0">
              <span className="block truncate text-base font-semibold tracking-tight text-white">
                StockFlow
              </span>
              <span className="block truncate text-[10px] font-medium uppercase tracking-wider text-white/60">
                Inventory Platform
              </span>
            </div>
          )}
        </Link>
        <button
          type="button"
          onClick={() => setMobileOpen(false)}
          className="rounded-md p-1.5 text-white/70 hover:bg-forest-light hover:text-white lg:hidden"
          aria-label="Close navigation menu"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      {/* Navigation groups */}
      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4" aria-label="Primary navigation">
        {SECTIONS.map((section) => {
          const items = NAV_ITEMS.filter((i) => i.section === section.key);
          return (
            <div key={section.key}>
              {!isCompact && (
                <p className="mb-1.5 px-3 text-[10px] font-semibold uppercase tracking-wider text-white/45">
                  {section.label}
                </p>
              )}
              <div className="space-y-1">
                {items.map((item) => {
                  const Icon = item.icon;
                  const isActive =
                    location.pathname === item.to ||
                    (item.to !== '/dashboard' && location.pathname.startsWith(`${item.to}/`));

                  if (!item.enabled) {
                    return (
                      <div
                        key={item.label}
                        aria-disabled="true"
                        title={isCompact ? `${item.label} (${item.badge ?? 'Planned'})` : 'Planned module — not yet active'}
                        className={`flex cursor-not-allowed items-center rounded-lg px-3 py-2 text-sm text-white/45 ${
                          isCompact ? 'justify-center' : 'justify-between'
                        }`}
                      >
                        <span className="flex items-center gap-3 overflow-hidden">
                          <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                          {!isCompact && <span className="truncate">{item.label}</span>}
                        </span>
                        {!isCompact && item.badge && (
                          <span className="rounded border border-white/15 bg-white/5 px-1.5 py-0.5 text-[10px] font-medium uppercase tracking-wide text-white/60">
                            {item.badge}
                          </span>
                        )}
                      </div>
                    );
                  }

                  return (
                    <Link
                      key={item.label}
                      to={item.to}
                      onClick={() => setMobileOpen(false)}
                      title={isCompact ? item.label : undefined}
                      className={`relative flex items-center rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                        isCompact ? 'justify-center' : 'gap-3'
                      } ${
                        isActive
                          ? 'bg-emerald text-white shadow-sm'
                          : 'text-white/85 hover:bg-forest-light hover:text-white'
                      }`}
                    >
                      {isActive && !isCompact && (
                        <span
                          aria-hidden="true"
                          className="absolute -left-3 top-1.5 bottom-1.5 w-1 rounded-r bg-warn"
                        />
                      )}
                      <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                      {!isCompact && <span className="truncate">{item.label}</span>}
                    </Link>
                  );
                })}
              </div>
            </div>
          );
        })}
      </nav>

      {/* Footer / collapse toggle */}
      <div className="border-t border-white/10 p-3">
        {!isCompact && (
          <div className="mb-2 flex items-center gap-2 rounded-lg bg-forest-light/70 px-3 py-2 text-xs text-white/80">
            <ShieldCheck className="h-4 w-4 shrink-0 text-emerald" aria-hidden="true" />
            <span className="truncate">Milestone M6 · Active</span>
          </div>
        )}
        <button
          type="button"
          onClick={() => setCollapsed((prev) => !prev)}
          className="hidden w-full items-center justify-center gap-2 rounded-lg px-2 py-2 text-xs font-medium text-white/70 transition-colors hover:bg-forest-light hover:text-white lg:flex"
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
        >
          {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
          {!isCompact && <span>Collapse</span>}
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-canvas">
      {/* Desktop sidebar */}
      <aside
        className={`hidden shrink-0 transition-[width] duration-200 lg:block ${
          collapsed ? 'w-[72px]' : 'w-64'
        }`}
      >
        {renderSidebar(collapsed)}
      </aside>

      {/* Mobile / tablet drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div
            className="fixed inset-0 bg-charcoal/50"
            onClick={() => setMobileOpen(false)}
            aria-hidden="true"
          />
          <aside className="relative z-50 w-64 max-w-[82vw]">{renderSidebar(false)}</aside>
        </div>
      )}

      {/* Main area */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-canvas-border bg-white px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="rounded-lg border border-canvas-border p-2 text-charcoal hover:bg-canvas lg:hidden"
              aria-label="Open navigation menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="hidden sm:block">
              <p className="text-sm font-semibold tracking-tight text-charcoal">Operations Console</p>
              <p className="text-xs text-charcoal-muted">Identity &amp; Core Infrastructure Active</p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Badge tone="emerald" className="hidden sm:inline-flex">
              <span className="h-1.5 w-1.5 rounded-full bg-emerald" aria-hidden="true" />
              M6 Live
            </Badge>
            <NotificationBellDropdown />

            <div className="relative">
              <button
                type="button"
                onClick={() => setMenuOpen((prev) => !prev)}
                className="flex items-center gap-2.5 rounded-lg border border-canvas-border bg-white px-2.5 py-1.5 text-left transition-colors hover:bg-canvas"
                aria-haspopup="menu"
                aria-expanded={menuOpen}
              >
                <span className="flex h-8 w-8 items-center justify-center rounded-full bg-forest text-xs font-semibold text-white">
                  {initials}
                </span>
                <span className="hidden sm:block">
                  <span className="block text-xs font-semibold text-charcoal">{fullName}</span>
                  <span className="block text-[11px] text-charcoal-muted">{user?.email}</span>
                </span>
              </button>

              {menuOpen && (
                <div
                  role="menu"
                  className="absolute right-0 mt-2 w-64 rounded-card border border-canvas-border bg-white p-2 shadow-elevated"
                >
                  <div className="border-b border-canvas-border px-3 py-2.5">
                    <p className="text-xs font-semibold text-charcoal">{fullName}</p>
                    <p className="truncate text-xs text-charcoal-muted">{user?.email}</p>
                    <div className="mt-2 flex flex-wrap gap-1">
                      {user?.roles.map((role) => (
                        <Badge key={role} tone="forest">
                          {role.replace('ROLE_', '')}
                        </Badge>
                      ))}
                    </div>
                  </div>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={handleLogout}
                    className="mt-1 flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-danger transition-colors hover:bg-danger-soft"
                  >
                    <LogOut className="h-4 w-4" />
                    <span>Sign out</span>
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 bg-white p-4 sm:p-6 lg:p-8">{children}</main>
      </div>
    </div>
  );
}
