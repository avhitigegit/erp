import { Routes, Route, Navigate } from 'react-router-dom'
import ProtectedRoute from './components/ProtectedRoute'
import AppLayout from './components/layout/AppLayout'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import NotFoundPage from './pages/NotFoundPage'

// Procurement
import PRListPage from './pages/procurement/PRListPage'
import PRCreatePage from './pages/procurement/PRCreatePage'
import PRDetailPage from './pages/procurement/PRDetailPage'
import POListPage from './pages/procurement/POListPage'
import PODetailPage from './pages/procurement/PODetailPage'
import SupplierListPage from './pages/procurement/SupplierListPage'
import QuotationListPage from './pages/procurement/QuotationListPage'

// Inventory
import ItemListPage from './pages/inventory/ItemListPage'
import StoreListPage from './pages/inventory/StoreListPage'
import GrnListPage from './pages/inventory/GrnListPage'
import GrnCreatePage from './pages/inventory/GrnCreatePage'
import IssueNoteListPage from './pages/inventory/IssueNoteListPage'
import IssueNoteCreatePage from './pages/inventory/IssueNoteCreatePage'
import StockBalancePage from './pages/inventory/StockBalancePage'
import StockLedgerPage from './pages/inventory/StockLedgerPage'

// Finance
import PettyCashPage from './pages/finance/PettyCashPage'
import PayablesPage from './pages/finance/PayablesPage'
import PaymentsPage from './pages/finance/PaymentsPage'
import BankPage from './pages/finance/BankPage'
import BudgetsPage from './pages/finance/BudgetsPage'

// HR
import EmployeesPage from './pages/hr/EmployeesPage'
import AttendancePage from './pages/hr/AttendancePage'
import LeavePage from './pages/hr/LeavePage'
import PayrollPage from './pages/hr/PayrollPage'

// Admin
import UsersPage from './pages/admin/UsersPage'
import RolesPage from './pages/admin/RolesPage'
import SettingsPage from './pages/admin/SettingsPage'
import WorkflowsPage from './pages/admin/WorkflowsPage'

export default function App() {
  return (
    <Routes>
      {/* Public */}
      <Route path="/login" element={<LoginPage />} />

      {/* Protected — all routes inside AppLayout */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<DashboardPage />} />

          {/* Procurement */}
          <Route path="/procurement/requisitions" element={<PRListPage />} />
          <Route path="/procurement/requisitions/new" element={<PRCreatePage />} />
          <Route path="/procurement/requisitions/:id" element={<PRDetailPage />} />
          <Route path="/procurement/purchase-orders" element={<POListPage />} />
          <Route path="/procurement/purchase-orders/:id" element={<PODetailPage />} />
          <Route path="/procurement/suppliers" element={<SupplierListPage />} />
          <Route path="/procurement/quotations" element={<QuotationListPage />} />

          {/* Inventory */}
          <Route path="/inventory/items" element={<ItemListPage />} />
          <Route path="/inventory/stores" element={<StoreListPage />} />
          <Route path="/inventory/grns" element={<GrnListPage />} />
          <Route path="/inventory/grns/new" element={<GrnCreatePage />} />
          <Route path="/inventory/issue-notes" element={<IssueNoteListPage />} />
          <Route path="/inventory/issue-notes/new" element={<IssueNoteCreatePage />} />
          <Route path="/inventory/stock" element={<StockBalancePage />} />
          <Route path="/inventory/stock/ledger" element={<StockLedgerPage />} />

          {/* Finance */}
          <Route path="/finance/petty-cash" element={<PettyCashPage />} />
          <Route path="/finance/payables" element={<PayablesPage />} />
          <Route path="/finance/payments" element={<PaymentsPage />} />
          <Route path="/finance/bank" element={<BankPage />} />
          <Route path="/finance/budgets" element={<BudgetsPage />} />

          {/* HR */}
          <Route path="/hr/employees" element={<EmployeesPage />} />
          <Route path="/hr/attendance" element={<AttendancePage />} />
          <Route path="/hr/leave" element={<LeavePage />} />
          <Route path="/hr/payroll" element={<PayrollPage />} />

          {/* Admin */}
          <Route path="/admin/users" element={<UsersPage />} />
          <Route path="/admin/roles" element={<RolesPage />} />
          <Route path="/admin/settings" element={<SettingsPage />} />
          <Route path="/admin/workflows" element={<WorkflowsPage />} />
        </Route>
      </Route>

      {/* 404 */}
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
