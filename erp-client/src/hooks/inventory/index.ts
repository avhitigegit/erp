import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import * as api from '../../api/inventory'
import type { CreateItemRequest, CreateGrnRequest, CreateIssueNoteRequest } from '../../types/inventory'

// ── Item Categories ────────────────────────────────────────────────────────────

export function useItemCategories() {
  return useQuery({
    queryKey: ['item-categories'],
    queryFn: api.listItemCategories,
    staleTime: 5 * 60 * 1000,
  })
}

// ── Items ─────────────────────────────────────────────────────────────────────

export function useItems(params: {
  search?: string
  categoryId?: string
  status?: string
  page?: number
  size?: number
}) {
  return useQuery({
    queryKey: ['items', params],
    queryFn: () => api.listItems(params),
  })
}

export function useCreateItem() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateItemRequest) => api.createItem(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['items'] })
      toast.success('Item created')
    },
    onError: () => toast.error('Failed to create item'),
  })
}

export function useItemSearch(search: string) {
  return useQuery({
    queryKey: ['item-search', search],
    queryFn: () => api.searchItems(search),
    enabled: search.length >= 2,
    staleTime: 30_000,
  })
}

// ── Stores ────────────────────────────────────────────────────────────────────

export function useStores() {
  return useQuery({
    queryKey: ['stores'],
    queryFn: api.listStores,
    staleTime: 5 * 60 * 1000,
  })
}

// ── Stock ─────────────────────────────────────────────────────────────────────

export function useStockBalance(
  params: { storeId?: string; itemId?: string; categoryId?: string },
  enabled = true,
) {
  return useQuery({
    queryKey: ['stock-balance', params],
    queryFn: () => api.getStockBalance(params),
    enabled: enabled && (!!params.storeId || !!params.itemId),
  })
}

export function useStockLedger(
  params: { itemId: string; storeId: string; from?: string; to?: string },
  enabled = true,
) {
  return useQuery({
    queryKey: ['stock-ledger', params],
    queryFn: () => api.getStockLedger(params),
    enabled: enabled && !!params.itemId && !!params.storeId,
  })
}

// ── GRNs ─────────────────────────────────────────────────────────────────────

export function useGrnList(params: {
  supplierId?: string
  storeId?: string
  page?: number
  size?: number
}) {
  return useQuery({
    queryKey: ['grns', params],
    queryFn: () => api.listGrns(params),
  })
}

export function useCreateGrn() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateGrnRequest) => api.createGrn(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['grns'] })
      void qc.invalidateQueries({ queryKey: ['stock-balance'] })
      toast.success('GRN created')
    },
    onError: () => toast.error('Failed to create GRN'),
  })
}

export function useConfirmGrn() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.confirmGrn(id),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['grns'] })
      void qc.invalidateQueries({ queryKey: ['stock-balance'] })
      toast.success('GRN confirmed — stock updated')
    },
    onError: () => toast.error('Failed to confirm GRN'),
  })
}

// ── Issue Notes ───────────────────────────────────────────────────────────────

export function useIssueNoteList(params: {
  storeId?: string
  page?: number
  size?: number
}) {
  return useQuery({
    queryKey: ['issue-notes', params],
    queryFn: () => api.listIssueNotes(params),
  })
}

export function useCreateIssueNote() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateIssueNoteRequest) => api.createIssueNote(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['issue-notes'] })
      void qc.invalidateQueries({ queryKey: ['stock-balance'] })
      toast.success('Issue note created')
    },
    onError: () => toast.error('Failed to create issue note'),
  })
}

export function useConfirmIssueNote() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.confirmIssueNote(id),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['issue-notes'] })
      void qc.invalidateQueries({ queryKey: ['stock-balance'] })
      toast.success('Issue note confirmed — stock deducted')
    },
    onError: () => toast.error('Failed to confirm issue note'),
  })
}

// ── POs for GRN linkage ───────────────────────────────────────────────────────

export function useIssuedPOs(supplierId: string) {
  return useQuery({
    queryKey: ['issued-pos', supplierId],
    queryFn: () => api.listIssuedPOs(supplierId),
    enabled: !!supplierId,
    staleTime: 30_000,
  })
}
