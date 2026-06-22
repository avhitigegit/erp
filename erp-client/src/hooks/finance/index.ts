import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import * as api from '../../api/finance'
import type { CreateVoucherRequest, RecordPaymentRequest, CreateBudgetRequest } from '../../types/finance'

// ── Expense Categories ────────────────────────────────────────────────────────

export function useExpenseCategories() {
  return useQuery({
    queryKey: ['expense-categories'],
    queryFn: api.listExpenseCategories,
    staleTime: 5 * 60 * 1000,
  })
}

// ── Petty Cash ────────────────────────────────────────────────────────────────

export function useFloats() {
  return useQuery({
    queryKey: ['petty-cash-floats'],
    queryFn: api.listFloats,
  })
}

export function useFloatVouchers(floatId: string) {
  return useQuery({
    queryKey: ['float-vouchers', floatId],
    queryFn: () => api.getFloatVouchers(floatId),
    enabled: !!floatId,
  })
}

export function useCreateVoucher() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ floatId, data }: { floatId: string; data: CreateVoucherRequest }) =>
      api.createVoucher(floatId, data),
    onSuccess: (_, vars) => {
      void qc.invalidateQueries({ queryKey: ['float-vouchers', vars.floatId] })
      void qc.invalidateQueries({ queryKey: ['petty-cash-floats'] })
      toast.success('Voucher submitted for approval')
    },
    onError: () => toast.error('Failed to create voucher'),
  })
}

export function useVoidVoucher() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => api.voidVoucher(id, reason),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['float-vouchers'] })
      void qc.invalidateQueries({ queryKey: ['petty-cash-floats'] })
      toast.success('Voucher voided')
    },
    onError: () => toast.error('Failed to void voucher'),
  })
}

export function useRequestReplenishment() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (floatId: string) => api.requestReplenishment(floatId),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['petty-cash-floats'] })
      toast.success('Replenishment requested')
    },
    onError: () => toast.error('Failed to request replenishment'),
  })
}

// ── Supplier Payables ─────────────────────────────────────────────────────────

export function usePayables(
  params: { supplierId?: string; status?: string; page?: number; size?: number },
  enabled = true,
) {
  return useQuery({
    queryKey: ['payables', params],
    queryFn: () => api.listPayables(params),
    enabled,
  })
}

export function useAgeingSummary() {
  return useQuery({
    queryKey: ['payables-ageing'],
    queryFn: api.getAgeingSummary,
    staleTime: 60_000,
  })
}

export function useRecordPayment() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: RecordPaymentRequest) => api.recordPayment(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['payables'] })
      void qc.invalidateQueries({ queryKey: ['payables-ageing'] })
      toast.success('Payment recorded')
    },
    onError: () => toast.error('Failed to record payment'),
  })
}

// ── Bank ─────────────────────────────────────────────────────────────────────

export function useBankAccounts() {
  return useQuery({
    queryKey: ['bank-accounts'],
    queryFn: api.listBankAccounts,
    staleTime: 5 * 60 * 1000,
  })
}

export function useBankTransactions(
  accountId: string,
  params: { page?: number; size?: number },
) {
  return useQuery({
    queryKey: ['bank-transactions', accountId, params],
    queryFn: () => api.getBankTransactions(accountId, params),
    enabled: !!accountId,
  })
}

export function useMarkReconciled() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (transactionId: string) => api.markReconciled(transactionId),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['bank-transactions'] })
      toast.success('Transaction marked as reconciled')
    },
    onError: () => toast.error('Failed to update reconciliation status'),
  })
}

// ── Budgets ───────────────────────────────────────────────────────────────────

export function useBudgets(year: number) {
  return useQuery({
    queryKey: ['budgets', year],
    queryFn: () => api.listBudgets(year),
  })
}

export function useCreateBudget() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateBudgetRequest) => api.createBudget(data),
    onSuccess: (data) => {
      void qc.invalidateQueries({ queryKey: ['budgets', data.year] })
      toast.success('Budget created')
    },
    onError: () => toast.error('Failed to create budget'),
  })
}

export function useUpdateBudget() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: CreateBudgetRequest }) =>
      api.updateBudget(id, data),
    onSuccess: (data) => {
      void qc.invalidateQueries({ queryKey: ['budgets', data.year] })
      toast.success('Budget updated')
    },
    onError: () => toast.error('Failed to update budget'),
  })
}

export function useFinanceDashboard() {
  return useQuery({
    queryKey: ['finance-dashboard'],
    queryFn: api.getFinanceDashboard,
    staleTime: 5 * 60 * 1000,
  })
}
