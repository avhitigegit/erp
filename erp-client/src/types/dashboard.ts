// ── Management Dashboard ──────────────────────────────────────────────────────

export interface ManagementDashboard {
  procurement: {
    openRequisitions: number
    pendingPOApprovals: number
    committedSpend: number
  }
  inventory: {
    totalStockValue: number
    zeroStockItems: number
    pendingGrns: number
  }
  finance: {
    totalPayables: number
    overduePayables: number
    bankBalance: number
    unreconciledTransactions: number
  }
  hr: {
    activeEmployees: number
    pendingLeaveRequests: number
    pendingApprovals: number
  }
}

// ── Procurement Dashboard ─────────────────────────────────────────────────────

export interface ProcurementDashboard {
  openPRs: number
  activePOs: number
  totalCommittedValue: number
  pendingGrns: number
  prByStatus: Array<{ status: string; count: number }>
  topSpendCategories: Array<{ categoryName: string; totalSpend: number }>
}

// ── Inventory Dashboard ───────────────────────────────────────────────────────

export interface InventoryDashboard {
  totalStockValue: number
  totalStockItems: number
  zeroStockItems: number
  stockByStore: Array<{ storeName: string; itemCount: number; totalValue: number }>
}

// ── Finance Dashboard ─────────────────────────────────────────────────────────

export interface FinanceDashboard {
  totalPayables: number
  overduePayables: number
  totalBankBalance: number
  unreconciledTransactions: number
  totalPettyCashBalance: number
  pettyCashSpendThisMonth: number
  supplierAgeing: {
    currentBalance: number
    overdue30: number
    overdue60: number
    overdue90Plus: number
    totalOutstanding: number
  }
}

// ── HR Dashboard ──────────────────────────────────────────────────────────────

export interface HrDashboard {
  activeEmployees: number
  onLeaveToday: number
  pendingLeaveRequests: number
  currentMonthPayrollCost: number
  payrollBySite: Array<{
    projectSiteId: string | null
    headcount: number
    totalGross: number
    totalNetPay: number
  }>
}
