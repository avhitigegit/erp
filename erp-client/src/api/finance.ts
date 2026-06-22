import apiClient from './client'
import type {
  Page,
  ExpenseCategory,
  PettyCashFloat,
  PettyCashVoucher,
  CreateVoucherRequest,
  SupplierPayable,
  AgeingSummary,
  SupplierPayment,
  RecordPaymentRequest,
  BankAccount,
  BankTransaction,
  Budget,
  CreateBudgetRequest,
  FinanceDashboard,
} from '../types/finance'

// ── Expense Categories ────────────────────────────────────────────────────────

export const listExpenseCategories = () =>
  apiClient.get<ExpenseCategory[]>('/finance/expense-categories').then(r => r.data)

// ── Petty Cash ────────────────────────────────────────────────────────────────

export const listFloats = () =>
  apiClient.get<PettyCashFloat[]>('/finance/petty-cash/floats').then(r => r.data)

export const getFloatVouchers = (floatId: string) =>
  apiClient.get<PettyCashVoucher[]>(`/finance/petty-cash/floats/${floatId}/vouchers`).then(r => r.data)

export const createVoucher = (floatId: string, data: CreateVoucherRequest) =>
  apiClient.post<PettyCashVoucher>(`/finance/petty-cash/floats/${floatId}/vouchers`, data).then(r => r.data)

export const voidVoucher = (voucherId: string, reason: string) =>
  apiClient.post(`/finance/petty-cash/vouchers/${voucherId}/void`, { reason })

export const requestReplenishment = (floatId: string) =>
  apiClient.post(`/finance/petty-cash/floats/${floatId}/replenishment-request`)

// ── Supplier Payables ─────────────────────────────────────────────────────────

export const listPayables = (params: {
  supplierId?: string
  status?: string
  page?: number
  size?: number
}) => apiClient.get<Page<SupplierPayable>>('/finance/payables', { params }).then(r => r.data)

export const getAgeingSummary = () =>
  apiClient.get<AgeingSummary>('/finance/payables/ageing').then(r => r.data)

export const recordPayment = (data: RecordPaymentRequest) =>
  apiClient.post<SupplierPayment>('/finance/payments', data).then(r => r.data)

// ── Bank ─────────────────────────────────────────────────────────────────────

export const listBankAccounts = () =>
  apiClient.get<BankAccount[]>('/finance/bank-accounts').then(r => r.data)

export const getBankTransactions = (
  accountId: string,
  params: { page?: number; size?: number },
) =>
  apiClient
    .get<Page<BankTransaction>>(`/finance/bank-accounts/${accountId}/transactions`, { params })
    .then(r => r.data)

export const markReconciled = (transactionId: string) =>
  apiClient
    .post<BankTransaction>(`/finance/bank-accounts/transactions/${transactionId}/reconcile`)
    .then(r => r.data)

// ── Budgets ───────────────────────────────────────────────────────────────────

export const listBudgets = (year: number) =>
  apiClient.get<Budget[]>('/finance/budgets', { params: { year } }).then(r => r.data)

export const createBudget = (data: CreateBudgetRequest) =>
  apiClient.post<Budget>('/finance/budgets', data).then(r => r.data)

export const updateBudget = (id: string, data: CreateBudgetRequest) =>
  apiClient.put<Budget>(`/finance/budgets/${id}`, data).then(r => r.data)

// ── Finance Dashboard ─────────────────────────────────────────────────────────

export const getFinanceDashboard = () =>
  apiClient.get<FinanceDashboard>('/dashboard/finance').then(r => r.data)
