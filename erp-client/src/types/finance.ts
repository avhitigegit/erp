export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

// ── Expense Categories ────────────────────────────────────────────────────────

export interface ExpenseCategory {
  id: string
  name: string
  defaultAccountId: string | null
  status: string
}

// ── Petty Cash ────────────────────────────────────────────────────────────────

export interface PettyCashFloat {
  id: string
  custodianUserId: string
  custodianName: string
  floatLimit: number
  currentBalance: number
  status: string
  createdAt: string
}

export interface PettyCashVoucher {
  id: string
  voucherNumber: string
  floatId: string
  voucherDate: string
  payee: string
  categoryId: string | null
  categoryName: string | null
  projectSiteId: string | null
  amount: number
  description: string
  status: string
  approvalInstanceId: string | null
  createdAt: string
}

export interface CreateVoucherRequest {
  voucherDate: string
  payee: string
  categoryId?: string
  projectSiteId?: string
  amount: number
  description: string
}

// ── Supplier Payables ─────────────────────────────────────────────────────────

export interface SupplierPayable {
  id: string
  supplierId: string
  supplierName: string
  sourceType: string
  sourceId: string
  sourceNumber: string | null
  originalAmount: number
  outstandingBalance: number
  dueDate: string
  status: string
  createdAt: string
}

export interface AgeingSummary {
  current: number
  overdue30: number
  overdue60: number
  overdue90Plus: number
  totalOutstanding: number
}

export interface SupplierPayment {
  id: string
  paymentNumber: string
  supplierId: string
  paymentDate: string
  paymentMethod: string
  totalAmount: number
  reference: string | null
  notes: string | null
  createdAt: string
}

export interface RecordPaymentRequest {
  supplierId: string
  paymentDate: string
  paymentMethod: string
  bankAccountId?: string
  totalAmount: number
  reference?: string
  notes?: string
  allocations: Array<{ payableId: string; allocatedAmount: number }>
}

// ── Bank ─────────────────────────────────────────────────────────────────────

export interface BankAccount {
  id: string
  accountName: string
  accountNumber: string | null
  bankName: string | null
  currentBalance: number
  isActive: boolean
}

export interface BankTransaction {
  id: string
  bankAccountId: string
  transactionDate: string
  type: string
  amount: number
  description: string | null
  isReconciled: boolean
  statementReference: string | null
  sourceType: string | null
  createdAt: string
}

// ── Budgets ───────────────────────────────────────────────────────────────────

export interface BudgetLine {
  month: number
  amount: number
}

export interface Budget {
  id: string
  year: number
  categoryId: string | null
  categoryName: string | null
  projectSiteId: string | null
  projectSiteName: string | null
  lines: BudgetLine[]
}

export interface CreateBudgetRequest {
  year: number
  categoryId?: string
  projectSiteId?: string
  lines: BudgetLine[]
}

// ── Finance Dashboard ─────────────────────────────────────────────────────────

export interface ExpenseBreakdownItem {
  categoryName: string
  budgetAmount: number
  actualAmount: number
  variance: number
}

export interface FinanceDashboard {
  expenseBreakdown: ExpenseBreakdownItem[]
  payablesAgeing: AgeingSummary
}
