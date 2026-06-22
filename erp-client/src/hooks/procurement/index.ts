import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import * as api from '../../api/procurement'
import type { CreateSupplierRequest, UpdateSupplierRequest, CreatePRRequest } from '../../types/procurement'

// ── Suppliers ─────────────────────────────────────────────────────────────────

export function useSuppliers(params: {
  search?: string
  status?: string
  page?: number
  size?: number
}) {
  return useQuery({
    queryKey: ['suppliers', params],
    queryFn: () => api.listSuppliers(params),
  })
}

export function useCreateSupplier() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateSupplierRequest) => api.createSupplier(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['suppliers'] })
      toast.success('Supplier created')
    },
    onError: () => toast.error('Failed to create supplier'),
  })
}

export function useUpdateSupplier() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateSupplierRequest }) =>
      api.updateSupplier(id, data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['suppliers'] })
      toast.success('Supplier updated')
    },
    onError: () => toast.error('Failed to update supplier'),
  })
}

export function useDeactivateSupplier() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.deactivateSupplier(id),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['suppliers'] })
      toast.success('Supplier deactivated')
    },
    onError: () => toast.error('Failed to deactivate supplier'),
  })
}

// For dropdowns (loads up to 200 active suppliers)
export function useAllSuppliers() {
  return useQuery({
    queryKey: ['suppliers', { status: 'ACTIVE', size: 200 }],
    queryFn: () => api.listSuppliers({ status: 'ACTIVE', size: 200 }),
    staleTime: 5 * 60 * 1000,
  })
}

// ── Purchase Requisitions ─────────────────────────────────────────────────────

export function usePRList(params: { status?: string; page?: number; size?: number }) {
  return useQuery({
    queryKey: ['prs', params],
    queryFn: () => api.listPRs(params),
  })
}

export function usePRDetail(id: string) {
  return useQuery({
    queryKey: ['pr', id],
    queryFn: () => api.getPR(id),
    enabled: !!id,
  })
}

export function useCreatePR() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreatePRRequest) => api.createPR(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['prs'] })
    },
    onError: () => toast.error('Failed to create requisition'),
  })
}

export function useSubmitPR() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.submitPR(id),
    onSuccess: (data) => {
      void qc.invalidateQueries({ queryKey: ['pr', data.id] })
      void qc.invalidateQueries({ queryKey: ['prs'] })
      toast.success('Requisition submitted for approval')
    },
    onError: () => toast.error('Failed to submit requisition'),
  })
}

export function useCancelPR() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => api.cancelPR(id, reason),
    onSuccess: (data) => {
      void qc.invalidateQueries({ queryKey: ['pr', data.id] })
      void qc.invalidateQueries({ queryKey: ['prs'] })
      toast.success('Requisition cancelled')
    },
    onError: () => toast.error('Failed to cancel requisition'),
  })
}

// ── Quotations ────────────────────────────────────────────────────────────────

export function useQuotationComparison(requisitionId: string, enabled: boolean) {
  return useQuery({
    queryKey: ['quotation-comparison', requisitionId],
    queryFn: () => api.getQuotationComparison(requisitionId),
    enabled,
  })
}

export function useAddQuotation() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({
      requisitionId,
      data,
    }: {
      requisitionId: string
      data: {
        supplierId: string
        quoteDate: string
        validityDate?: string
        paymentTerms: string
        creditDays?: number
        notes?: string
        lines: Array<{ prLineId: string; unitPrice: number; remarks?: string }>
      }
    }) => api.addQuotation(requisitionId, data),
    onSuccess: (_, vars) => {
      void qc.invalidateQueries({ queryKey: ['quotation-comparison', vars.requisitionId] })
      toast.success('Quotation added')
    },
    onError: () => toast.error('Failed to add quotation'),
  })
}

export function useSelectQuotation() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({
      requisitionId,
      quotationId,
      justification,
    }: {
      requisitionId: string
      quotationId: string
      justification?: string
    }) => api.selectQuotation(requisitionId, quotationId, justification),
    onSuccess: (_, vars) => {
      void qc.invalidateQueries({ queryKey: ['pr', vars.requisitionId] })
      void qc.invalidateQueries({ queryKey: ['quotation-comparison', vars.requisitionId] })
      void qc.invalidateQueries({ queryKey: ['prs'] })
      toast.success('Quotation selected')
    },
    onError: () => toast.error('Failed to select quotation'),
  })
}

export function useCreatePOFromQuotation() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: { requisitionId: string; expectedDeliveryDate?: string; notes?: string }) =>
      api.createPOFromQuotation(data),
    onSuccess: (_, vars) => {
      void qc.invalidateQueries({ queryKey: ['pr', vars.requisitionId] })
      void qc.invalidateQueries({ queryKey: ['prs'] })
      void qc.invalidateQueries({ queryKey: ['pos'] })
      toast.success('Purchase Order created')
    },
    onError: () => toast.error('Failed to create Purchase Order'),
  })
}

// ── Purchase Orders ───────────────────────────────────────────────────────────

export function usePOList(params: { status?: string; page?: number; size?: number }) {
  return useQuery({
    queryKey: ['pos', params],
    queryFn: () => api.listPOs(params),
  })
}

export function usePODetail(id: string) {
  return useQuery({
    queryKey: ['po', id],
    queryFn: () => api.getPO(id),
    enabled: !!id,
  })
}

export function useIssuePO() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.issuePO(id),
    onSuccess: (data) => {
      void qc.invalidateQueries({ queryKey: ['po', data.id] })
      void qc.invalidateQueries({ queryKey: ['pos'] })
      toast.success('Purchase Order issued')
    },
    onError: () => toast.error('Failed to issue Purchase Order'),
  })
}

export function useCancelPO() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => api.cancelPO(id, reason),
    onSuccess: (data) => {
      void qc.invalidateQueries({ queryKey: ['po', data.id] })
      void qc.invalidateQueries({ queryKey: ['pos'] })
      toast.success('Purchase Order cancelled')
    },
    onError: () => toast.error('Failed to cancel Purchase Order'),
  })
}

// ── Reference data ────────────────────────────────────────────────────────────

export function useProjectSites() {
  return useQuery({
    queryKey: ['project-sites'],
    queryFn: api.listProjectSites,
    staleTime: 5 * 60 * 1000,
  })
}

export function useItemSearch(search: string) {
  return useQuery({
    queryKey: ['items', 'search', search],
    queryFn: () => api.searchItems(search),
    enabled: search.length >= 2,
    staleTime: 30_000,
  })
}
