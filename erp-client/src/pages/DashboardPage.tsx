import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'
import * as dashApi from '../api/dashboard'
import StatCard from '../components/dashboard/StatCard'
import DonutChart from '../components/dashboard/DonutChart'
import BarChart from '../components/dashboard/BarChart'

// ── Shared helpers ────────────────────────────────────────────────────────────

function fmt(n: number | null | undefined) {
  if (n == null) return '—'
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2 })
}

function fmtInt(n: number | null | undefined) {
  if (n == null) return '—'
  return n.toLocaleString('en-LK')
}

function AgeingBar({
  label, amount, color,
}: { label: string; amount: number; color: string }) {
  return (
    <div className={`bg-white rounded-xl border-l-4 ${color} p-4 shadow-sm`}>
      <div className="text-xs text-gray-500 mb-1">{label}</div>
      <div className="text-lg font-bold text-gray-900">LKR {fmt(amount)}</div>
    </div>
  )
}

// ── Role detection ────────────────────────────────────────────────────────────

function detectRole(permissions: string[]): 'management' | 'procurement' | 'inventory' | 'finance' | 'hr' {
  if (permissions.some(p => p.startsWith('platform:'))) return 'management'
  if (permissions.some(p => p.startsWith('procurement:'))) return 'procurement'
  if (permissions.some(p => p.startsWith('inventory:'))) return 'inventory'
  if (permissions.some(p => p.startsWith('finance:'))) return 'finance'
  return 'hr'
}

// ── Management Dashboard ──────────────────────────────────────────────────────

function ManagementDashboard() {
  const { data: mgmt, isLoading: l1 } = useQuery({ queryKey: ['dash-management'], queryFn: dashApi.getManagementDashboard })
  const { data: proc, isLoading: l2 } = useQuery({ queryKey: ['dash-procurement'], queryFn: dashApi.getProcurementDashboard })
  const { data: inv,  isLoading: l3 } = useQuery({ queryKey: ['dash-inventory'],  queryFn: dashApi.getInventoryDashboard })
  const { data: fin,  isLoading: l4 } = useQuery({ queryKey: ['dash-finance'],    queryFn: dashApi.getFinanceDashboard })
  const { data: hr,   isLoading: l5 } = useQuery({ queryKey: ['dash-hr'],         queryFn: dashApi.getHrDashboard })
  const navigate = useNavigate()

  const prStatusData = (proc?.prByStatus ?? []).map(r => ({ name: r.status.replace('_', ' '), value: r.count }))
  const spendData    = (proc?.topSpendCategories ?? []).slice(0, 8).map(r => ({ name: r.categoryName, value: r.totalSpend }))
  const storeData    = (inv?.stockByStore ?? []).map(r => ({ name: r.storeName, value: r.totalValue }))
  const siteData     = (hr?.payrollBySite ?? []).map(r => ({ name: r.projectSiteId ?? 'Unassigned', value: r.totalNetPay }))

  return (
    <div className="space-y-6">
      {/* KPI row */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          label="Open Requisitions"
          value={fmtInt(mgmt?.procurement.openRequisitions)}
          accent="border-blue-500"
          loading={l1}
          onClick={() => navigate('/procurement/requisitions')}
        />
        <StatCard
          label="Active Employees"
          value={fmtInt(mgmt?.hr.activeEmployees)}
          accent="border-indigo-500"
          loading={l1}
          onClick={() => navigate('/hr/employees')}
        />
        <StatCard
          label="Total Payables"
          value={mgmt ? `LKR ${fmt(mgmt.finance.totalPayables)}` : undefined}
          sub={mgmt ? `LKR ${fmt(mgmt.finance.overduePayables)} overdue` : undefined}
          accent="border-red-500"
          loading={l1}
          onClick={() => navigate('/finance/payables')}
        />
        <StatCard
          label="Total Stock Value"
          value={mgmt ? `LKR ${fmt(mgmt.inventory.totalStockValue)}` : undefined}
          sub={mgmt ? `${fmtInt(mgmt.inventory.zeroStockItems)} zero-stock items` : undefined}
          accent="border-emerald-500"
          loading={l1}
          onClick={() => navigate('/inventory/stock')}
        />
      </div>

      {/* Cash Position row */}
      <div>
        <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide mb-3">Cash Position</h2>
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <StatCard
            label="Bank Balance"
            value={fin ? `LKR ${fmt(fin.totalBankBalance)}` : undefined}
            accent="border-green-500"
            loading={l4}
            onClick={() => navigate('/finance/bank')}
          />
          <StatCard
            label="Petty Cash"
            value={fin ? `LKR ${fmt(fin.totalPettyCashBalance)}` : undefined}
            sub={fin ? `LKR ${fmt(fin.pettyCashSpendThisMonth)} spent this month` : undefined}
            accent="border-yellow-500"
            loading={l4}
            onClick={() => navigate('/finance/petty-cash')}
          />
          <StatCard
            label="Overdue Payables"
            value={fin ? `LKR ${fmt(fin.overduePayables)}` : undefined}
            accent="border-red-400"
            loading={l4}
          />
          <StatCard
            label="Unreconciled Txns"
            value={fmtInt(fin?.unreconciledTransactions)}
            accent="border-orange-400"
            loading={l4}
            onClick={() => navigate('/finance/bank')}
          />
        </div>
      </div>

      {/* Charts row 1 */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <DonutChart
          title="Purchase Requisitions by Status"
          data={prStatusData}
          loading={l2}
        />
        <BarChart
          title="Top Spend Categories (This Year)"
          data={spendData}
          loading={l2}
          valuePrefix="LKR "
          formatValue={(v) => `LKR ${fmt(v)}`}
        />
      </div>

      {/* Charts row 2 */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <BarChart
          title="Stock Value by Store"
          data={storeData}
          loading={l3}
          color="#22c55e"
          valuePrefix="LKR "
          formatValue={(v) => `LKR ${fmt(v)}`}
        />
        <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
          <h3 className="text-sm font-semibold text-gray-700 mb-3">Supplier Ageing</h3>
          {l4 ? (
            <div className="space-y-2 animate-pulse">
              {[1,2,3,4].map(i => <div key={i} className="h-16 bg-gray-200 rounded-xl" />)}
            </div>
          ) : (
            <div className="grid grid-cols-2 gap-3">
              <AgeingBar label="Current"       amount={fin?.supplierAgeing.currentBalance ?? 0} color="border-green-500" />
              <AgeingBar label="1–30 days"     amount={fin?.supplierAgeing.overdue30 ?? 0}      color="border-yellow-400" />
              <AgeingBar label="31–60 days"    amount={fin?.supplierAgeing.overdue60 ?? 0}      color="border-orange-400" />
              <AgeingBar label="60+ days"      amount={fin?.supplierAgeing.overdue90Plus ?? 0}  color="border-red-500" />
            </div>
          )}
        </div>
      </div>

      {/* HR + Payroll by Site row */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="grid grid-cols-2 gap-4 content-start">
          <h2 className="col-span-2 text-sm font-semibold text-gray-500 uppercase tracking-wide">HR Overview</h2>
          <StatCard
            label="Active Employees"
            value={fmtInt(hr?.activeEmployees)}
            accent="border-indigo-500"
            loading={l5}
            onClick={() => navigate('/hr/employees')}
          />
          <StatCard
            label="On Leave Today"
            value={fmtInt(hr?.onLeaveToday)}
            accent="border-blue-400"
            loading={l5}
            onClick={() => navigate('/hr/leave')}
          />
          <StatCard
            label="Pending Leave Requests"
            value={fmtInt(hr?.pendingLeaveRequests)}
            accent="border-yellow-500"
            loading={l5}
            onClick={() => navigate('/hr/leave')}
          />
          <StatCard
            label="Payroll Cost (Month)"
            value={hr ? `LKR ${fmt(hr.currentMonthPayrollCost)}` : undefined}
            accent="border-purple-500"
            loading={l5}
            onClick={() => navigate('/hr/payroll')}
          />
        </div>
        <BarChart
          title="Payroll Net Pay by Site"
          data={siteData}
          loading={l5}
          color="#8b5cf6"
          valuePrefix="LKR "
          formatValue={(v) => `LKR ${fmt(v)}`}
        />
      </div>

      {/* Pending Approvals widget */}
      <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
        <h3 className="text-sm font-semibold text-gray-700 mb-3">Pending Approvals</h3>
        <div className="flex flex-wrap gap-3">
          <a
            href="/api/approvals/pending"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center gap-2 px-4 py-2 bg-indigo-50 border border-indigo-200 rounded-lg hover:bg-indigo-100 transition-colors"
          >
            <span className="text-sm font-medium text-indigo-700">Total Pending</span>
            <span className="bg-indigo-600 text-white text-xs font-bold px-2 py-0.5 rounded-full">
              {l1 ? '…' : fmtInt(mgmt?.hr.pendingApprovals)}
            </span>
          </a>
          <a
            href="/procurement/requisitions?status=pending_approval"
            className="flex items-center gap-2 px-4 py-2 bg-blue-50 border border-blue-200 rounded-lg hover:bg-blue-100 transition-colors"
          >
            <span className="text-sm font-medium text-blue-700">PR Approvals</span>
            <span className="bg-blue-600 text-white text-xs font-bold px-2 py-0.5 rounded-full">
              {l1 ? '…' : fmtInt(mgmt?.procurement.pendingPOApprovals)}
            </span>
          </a>
          <a
            href="/hr/leave?status=pending_approval"
            className="flex items-center gap-2 px-4 py-2 bg-yellow-50 border border-yellow-200 rounded-lg hover:bg-yellow-100 transition-colors"
          >
            <span className="text-sm font-medium text-yellow-700">Leave Requests</span>
            <span className="bg-yellow-500 text-white text-xs font-bold px-2 py-0.5 rounded-full">
              {l1 ? '…' : fmtInt(mgmt?.hr.pendingLeaveRequests)}
            </span>
          </a>
        </div>
      </div>
    </div>
  )
}

// ── Procurement Dashboard ─────────────────────────────────────────────────────

function ProcurementDashboard() {
  const { data, isLoading } = useQuery({ queryKey: ['dash-procurement'], queryFn: dashApi.getProcurementDashboard })
  const navigate = useNavigate()

  const prStatusData = (data?.prByStatus ?? []).map(r => ({ name: r.status.replace('_', ' '), value: r.count }))
  const spendData    = (data?.topSpendCategories ?? []).slice(0, 8).map(r => ({ name: r.categoryName, value: r.totalSpend }))

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Open PRs"          value={fmtInt(data?.openPRs)}            accent="border-blue-500"   loading={isLoading} onClick={() => navigate('/procurement/requisitions')} />
        <StatCard label="Active POs"         value={fmtInt(data?.activePOs)}          accent="border-green-500"  loading={isLoading} onClick={() => navigate('/procurement/purchase-orders')} />
        <StatCard label="Committed Value"    value={data ? `LKR ${fmt(data.totalCommittedValue)}` : undefined} accent="border-purple-500" loading={isLoading} />
        <StatCard label="Pending GRNs"       value={fmtInt(data?.pendingGrns)}        accent="border-orange-500" loading={isLoading} onClick={() => navigate('/inventory/grns')} />
      </div>
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <DonutChart title="PRs by Status" data={prStatusData} loading={isLoading} />
        <BarChart title="Top Spend Categories (This Year)" data={spendData} loading={isLoading} valuePrefix="LKR " formatValue={(v) => `LKR ${fmt(v)}`} />
      </div>
    </div>
  )
}

// ── Inventory Dashboard ───────────────────────────────────────────────────────

function InventoryDashboard() {
  const { data, isLoading } = useQuery({ queryKey: ['dash-inventory'], queryFn: dashApi.getInventoryDashboard })
  const navigate = useNavigate()

  const storeData = (data?.stockByStore ?? []).map(r => ({ name: r.storeName, value: r.totalValue }))

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
        <StatCard label="Total Stock Value"  value={data ? `LKR ${fmt(data.totalStockValue)}` : undefined} accent="border-emerald-500" loading={isLoading} onClick={() => navigate('/inventory/stock')} />
        <StatCard label="Total Stock Items"  value={fmtInt(data?.totalStockItems)}  accent="border-blue-500"  loading={isLoading} />
        <StatCard label="Zero-Stock Items"   value={fmtInt(data?.zeroStockItems)}   accent="border-red-500"   loading={isLoading} />
      </div>
      <BarChart title="Stock Value by Store" data={storeData} loading={isLoading} color="#22c55e" valuePrefix="LKR " formatValue={(v) => `LKR ${fmt(v)}`} />
    </div>
  )
}

// ── Finance Dashboard ─────────────────────────────────────────────────────────

function FinanceDashboard() {
  const { data, isLoading } = useQuery({ queryKey: ['dash-finance'], queryFn: dashApi.getFinanceDashboard })
  const navigate = useNavigate()

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Total Payables"     value={data ? `LKR ${fmt(data.totalPayables)}` : undefined}         accent="border-red-500"    loading={isLoading} onClick={() => navigate('/finance/payables')} />
        <StatCard label="Overdue Payables"   value={data ? `LKR ${fmt(data.overduePayables)}` : undefined}       accent="border-orange-500" loading={isLoading} />
        <StatCard label="Bank Balance"       value={data ? `LKR ${fmt(data.totalBankBalance)}` : undefined}      accent="border-green-500"  loading={isLoading} onClick={() => navigate('/finance/bank')} />
        <StatCard label="Petty Cash Balance" value={data ? `LKR ${fmt(data.totalPettyCashBalance)}` : undefined} accent="border-yellow-500" loading={isLoading} onClick={() => navigate('/finance/petty-cash')} />
      </div>
      <div>
        <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide mb-3">Supplier Ageing</h2>
        <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
          <AgeingBar label="Current"         amount={data?.supplierAgeing.currentBalance ?? 0}  color="border-green-500" />
          <AgeingBar label="1–30 days"       amount={data?.supplierAgeing.overdue30 ?? 0}       color="border-yellow-400" />
          <AgeingBar label="31–60 days"      amount={data?.supplierAgeing.overdue60 ?? 0}       color="border-orange-400" />
          <AgeingBar label="60+ days"        amount={data?.supplierAgeing.overdue90Plus ?? 0}   color="border-red-500" />
          <AgeingBar label="Total Outstanding" amount={data?.supplierAgeing.totalOutstanding ?? 0} color="border-gray-400" />
        </div>
      </div>
      <div className="grid grid-cols-2 gap-4">
        <StatCard label="Unreconciled Txns" value={fmtInt(data?.unreconciledTransactions)} accent="border-purple-400" loading={isLoading} onClick={() => navigate('/finance/bank')} />
        <StatCard label="Petty Cash Spend (Month)" value={data ? `LKR ${fmt(data.pettyCashSpendThisMonth)}` : undefined} accent="border-indigo-400" loading={isLoading} />
      </div>
    </div>
  )
}

// ── HR Dashboard ──────────────────────────────────────────────────────────────

function HrDashboard() {
  const { data, isLoading } = useQuery({ queryKey: ['dash-hr'], queryFn: dashApi.getHrDashboard })
  const navigate = useNavigate()

  const siteData = (data?.payrollBySite ?? []).map(r => ({ name: r.projectSiteId ?? 'Unassigned', value: r.totalNetPay }))

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Active Employees"       value={fmtInt(data?.activeEmployees)}          accent="border-indigo-500" loading={isLoading} onClick={() => navigate('/hr/employees')} />
        <StatCard label="On Leave Today"         value={fmtInt(data?.onLeaveToday)}             accent="border-blue-400"   loading={isLoading} onClick={() => navigate('/hr/leave')} />
        <StatCard label="Pending Leave Requests" value={fmtInt(data?.pendingLeaveRequests)}     accent="border-yellow-500" loading={isLoading} onClick={() => navigate('/hr/leave')} />
        <StatCard label="Payroll Cost (Month)"   value={data ? `LKR ${fmt(data.currentMonthPayrollCost)}` : undefined} accent="border-purple-500" loading={isLoading} onClick={() => navigate('/hr/payroll')} />
      </div>
      <BarChart title="Net Pay by Site (Current Month)" data={siteData} loading={isLoading} color="#8b5cf6" valuePrefix="LKR " formatValue={(v) => `LKR ${fmt(v)}`} />
    </div>
  )
}

// ── Main DashboardPage ────────────────────────────────────────────────────────

const ROLE_LABELS: Record<string, string> = {
  management:  'Management Overview',
  procurement: 'Procurement Overview',
  inventory:   'Inventory Overview',
  finance:     'Finance Overview',
  hr:          'HR Overview',
}

export default function DashboardPage() {
  const { user } = useAuth()
  const role = user ? detectRole(user.permissions) : 'management'

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">{ROLE_LABELS[role]}</h1>
        <p className="mt-1 text-sm text-gray-500">
          Welcome back, <span className="font-medium text-gray-700">{user?.username}</span>
        </p>
      </div>

      {role === 'management'  && <ManagementDashboard />}
      {role === 'procurement' && <ProcurementDashboard />}
      {role === 'inventory'   && <InventoryDashboard />}
      {role === 'finance'     && <FinanceDashboard />}
      {role === 'hr'          && <HrDashboard />}
    </div>
  )
}
