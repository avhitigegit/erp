import apiClient from './client'
import type {
  Page,
  Supplier,
  SupplierListItem,
  CreateSupplierRequest,
  UpdateSupplierRequest,
  PRSummary,
  PRDetail,
  CreatePRRequest,
  Quotation,
  QuotationComparison,
  POSummary,
  PODetail,
  ProjectSite,
  Item,
} from '../types/procurement'

// ── Suppliers ─────────────────────────────────────────────────────────────────

export const listSuppliers = (params: { search?: string; status?: string; page?: number; size?: number }) =>
  apiClient.get<Page<SupplierListItem>>('/procurement/suppliers', { params }).then(r => r.data)

export const createSupplier = (data: CreateSupplierRequest) =>
  apiClient.post<Supplier>('/procurement/suppliers', data).then(r => r.data)

export const updateSupplier = (id: string, data: UpdateSupplierRequest) =>
  apiClient.put<Supplier>(`/procurement/suppliers/${id}`, data).then(r => r.data)

export const deactivateSupplier = (id: string) =>
  apiClient.delete(`/procurement/suppliers/${id}`)

// ── Purchase Requisitions ─────────────────────────────────────────────────────

export const listPRs = (params: { status?: string; page?: number; size?: number }) =>
  apiClient.get<Page<PRSummary>>('/procurement/requisitions', { params }).then(r => r.data)

export const getPR = (id: string) =>
  apiClient.get<PRDetail>(`/procurement/requisitions/${id}`).then(r => r.data)

export const createPR = (data: CreatePRRequest) =>
  apiClient.post<PRDetail>('/procurement/requisitions', data).then(r => r.data)

export const submitPR = (id: string) =>
  apiClient.post<PRDetail>(`/procurement/requisitions/${id}/submit`).then(r => r.data)

export const cancelPR = (id: string, reason: string) =>
  apiClient.post<PRDetail>(`/procurement/requisitions/${id}/cancel`, { reason }).then(r => r.data)

// ── Quotations ────────────────────────────────────────────────────────────────

export const getQuotationComparison = (requisitionId: string) =>
  apiClient.get<QuotationComparison>(`/procurement/requisitions/${requisitionId}/quotation-comparison`).then(r => r.data)

export const addQuotation = (
  requisitionId: string,
  data: {
    supplierId: string
    quoteDate: string
    validityDate?: string
    paymentTerms: string
    creditDays?: number
    notes?: string
    lines: Array<{ prLineId: string; unitPrice: number; remarks?: string }>
  },
) => apiClient.post<Quotation>(`/procurement/requisitions/${requisitionId}/quotations`, data).then(r => r.data)

export const selectQuotation = (
  requisitionId: string,
  selectedQuotationId: string,
  justification?: string,
) =>
  apiClient.post(`/procurement/requisitions/${requisitionId}/select-quotation`, {
    selectedQuotationId,
    justification,
  })

// ── Purchase Orders ───────────────────────────────────────────────────────────

export const listPOs = (params: { status?: string; page?: number; size?: number }) =>
  apiClient.get<Page<POSummary>>('/procurement/purchase-orders', { params }).then(r => r.data)

export const getPO = (id: string) =>
  apiClient.get<PODetail>(`/procurement/purchase-orders/${id}`).then(r => r.data)

export const createPOFromQuotation = (data: {
  requisitionId: string
  expectedDeliveryDate?: string
  notes?: string
}) => apiClient.post<PODetail>('/procurement/purchase-orders/from-quotation', data).then(r => r.data)

export const issuePO = (id: string) =>
  apiClient.post<PODetail>(`/procurement/purchase-orders/${id}/issue`).then(r => r.data)

export const cancelPO = (id: string, reason: string) =>
  apiClient.post<PODetail>(`/procurement/purchase-orders/${id}/cancel`, { reason }).then(r => r.data)

// ── Reference data ────────────────────────────────────────────────────────────

export const listProjectSites = () =>
  apiClient.get<ProjectSite[]>('/platform/project-sites').then(r => r.data)

export const searchItems = (search: string) =>
  apiClient
    .get<Page<Item>>('/inventory/items', { params: { search, size: 20, status: 'ACTIVE' } })
    .then(r => r.data)
