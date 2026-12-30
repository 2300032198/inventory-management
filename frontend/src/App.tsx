import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from './context/AuthContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { ProductsPage } from './pages/ProductsPage';
import { ProductFormPage } from './pages/ProductFormPage';
import { ProductDetailPage } from './pages/ProductDetailPage';
import { CategoriesPage } from './pages/CategoriesPage';
import { SuppliersPage } from './pages/SuppliersPage';
import { SupplierFormPage } from './pages/SupplierFormPage';
import { SupplierDetailPage } from './pages/SupplierDetailPage';
import { WarehousesPage } from './pages/WarehousesPage';
import { WarehouseFormPage } from './pages/WarehouseFormPage';
import { WarehouseDetailPage } from './pages/WarehouseDetailPage';
import { WarehouseHierarchyPage } from './pages/WarehouseHierarchyPage';
import { InventoryBalancesPage } from './pages/InventoryBalancesPage';
import { InventoryLedgerPage } from './pages/InventoryLedgerPage';
import { ReservationsPage } from './pages/ReservationsPage';
import { TransfersPage } from './pages/TransfersPage';
import { ReconciliationPage } from './pages/ReconciliationPage';
import { ProcurementDashboardPage } from './pages/ProcurementDashboardPage';
import { PurchaseOrdersPage } from './pages/PurchaseOrdersPage';
import { PurchaseOrderDetailPage } from './pages/PurchaseOrderDetailPage';
import { ApprovalInboxPage } from './pages/ApprovalInboxPage';
import { GrnsPage } from './pages/GrnsPage';
import { GrnDetailPage } from './pages/GrnDetailPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { NotificationPreferencesPage } from './pages/NotificationPreferencesPage';
import { UnauthorizedPage } from './pages/UnauthorizedPage';
import { NotFoundPage } from './pages/NotFoundPage';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/products"
        element={
          <ProtectedRoute>
            <ProductsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/products/new"
        element={
          <ProtectedRoute>
            <ProductFormPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/products/:id"
        element={
          <ProtectedRoute>
            <ProductDetailPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/products/:id/edit"
        element={
          <ProtectedRoute>
            <ProductFormPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/categories"
        element={
          <ProtectedRoute>
            <CategoriesPage />
          </ProtectedRoute>
        }
      />
      <Route path="/suppliers" element={<ProtectedRoute><SuppliersPage /></ProtectedRoute>} />
      <Route path="/suppliers/new" element={<ProtectedRoute><SupplierFormPage /></ProtectedRoute>} />
      <Route path="/suppliers/:id" element={<ProtectedRoute><SupplierDetailPage /></ProtectedRoute>} />
      <Route path="/suppliers/:id/edit" element={<ProtectedRoute><SupplierFormPage /></ProtectedRoute>} />
      <Route path="/warehouses" element={<ProtectedRoute><WarehousesPage /></ProtectedRoute>} />
      <Route path="/warehouses/new" element={<ProtectedRoute><WarehouseFormPage /></ProtectedRoute>} />
      <Route path="/warehouses/:id" element={<ProtectedRoute><WarehouseDetailPage /></ProtectedRoute>} />
      <Route path="/warehouses/:id/edit" element={<ProtectedRoute><WarehouseFormPage /></ProtectedRoute>} />
      <Route path="/warehouses/:id/hierarchy" element={<ProtectedRoute><WarehouseHierarchyPage /></ProtectedRoute>} />
      <Route path="/inventory/balances" element={<ProtectedRoute><InventoryBalancesPage /></ProtectedRoute>} />
      <Route path="/inventory/ledger" element={<ProtectedRoute><InventoryLedgerPage /></ProtectedRoute>} />
      <Route path="/inventory/reservations" element={<ProtectedRoute><ReservationsPage /></ProtectedRoute>} />
      <Route path="/inventory/transfers" element={<ProtectedRoute><TransfersPage /></ProtectedRoute>} />
      <Route path="/inventory/reconciliation" element={<ProtectedRoute><ReconciliationPage /></ProtectedRoute>} />
      <Route path="/procurement" element={<ProtectedRoute><ProcurementDashboardPage /></ProtectedRoute>} />
      <Route path="/procurement/approvals" element={<ProtectedRoute><ApprovalInboxPage /></ProtectedRoute>} />
      <Route path="/procurement/purchase-orders" element={<ProtectedRoute><PurchaseOrdersPage /></ProtectedRoute>} />
      <Route path="/procurement/purchase-orders/:id" element={<ProtectedRoute><PurchaseOrderDetailPage /></ProtectedRoute>} />
      <Route path="/procurement/grns" element={<ProtectedRoute><GrnsPage /></ProtectedRoute>} />
      <Route path="/procurement/grns/:id" element={<ProtectedRoute><GrnDetailPage /></ProtectedRoute>} />
      <Route path="/purchase-orders" element={<Navigate to="/procurement/purchase-orders" replace />} />
      <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
      <Route path="/notifications/preferences" element={<ProtectedRoute><NotificationPreferencesPage /></ProtectedRoute>} />
      <Route path="/unauthorized" element={<UnauthorizedPage />} />
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </BrowserRouter>
    </QueryClientProvider>
  );
}

export default App;
