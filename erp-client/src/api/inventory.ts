import apiClient from './client'
import type {
  Page,
  ItemCategory,
  ItemListItem,
  CreateItemRequest,
  Store,
  StockBalanceItem,
  StockLedgerEntry,
  GrnSummary,
  GrnDetail,
  CreateGrnRequest,
  IssueNoteSummary,
  IssueNoteDetail,
  CreateIssueNoteRequest,
} from '../types/inventory'

// ── Item Categories ────────────────────────────────────────────────────────────

export const listItemCategories = () =>
  apiClient.get<ItemCategory[]>('/inventory/item-categories').then(r => r.data)

// ── Items ─────────────────────────────────────────────────────────────────────

export const listItems = (params: {
  search?: string
  categoryId?: string
  status?: string
  page?: number
  size?: number
}) => apiClient.get<Page<ItemListItem>>('/inventory/items', { params }).then(r => r.data)

export const createItem = (data: CreateItemRequest) =>
  apiClient.post<ItemListItem>('/inventory/items', data).then(r => r.data)

export const searchItems = (search: string) =>
  apiClient
    .get<Page<ItemListItem>>('/inventory/items', { params: { search, size: 20, status: 'ACTIVE' } })
    .then(r => r.data)

// ── Stores ────────────────────────────────────────────────────────────────────

export const listStores = () =>
  apiClient.get<Store[]>('/inventory/stores').then(r => r.data)

// ── Stock ─────────────────────────────────────────────────────────────────────

export const getStockBalance = (params: {
  storeId?: string
  itemId?: string
  categoryId?: string
}) => apiClient.get<StockBalanceItem[]>('/inventory/stock/balance', { params }).then(r => r.data)

export const getStockLedger = (params: {
  itemId: string
  storeId: string
  from?: string
  to?: string
}) => apiClient.get<StockLedgerEntry[]>('/inventory/stock/ledger', { params }).then(r => r.data)

// ── GRNs ─────────────────────────────────────────────────────────────────────

export const listGrns = (params: {
  poId?: string
  supplierId?: string
  storeId?: string
  page?: number
  size?: number
}) => apiClient.get<Page<GrnSummary>>('/inventory/grns', { params }).then(r => r.data)

export const getGrn = (id: string) =>
  apiClient.get<GrnDetail>(`/inventory/grns/${id}`).then(r => r.data)

export const createGrn = (data: CreateGrnRequest) =>
  apiClient.post<GrnDetail>('/inventory/grns', data).then(r => r.data)

export const confirmGrn = (id: string) =>
  apiClient.post<GrnDetail>(`/inventory/grns/${id}/confirm`).then(r => r.data)

// ── Issue Notes ───────────────────────────────────────────────────────────────

export const listIssueNotes = (params: {
  storeId?: string
  page?: number
  size?: number
}) => apiClient.get<Page<IssueNoteSummary>>('/inventory/issue-notes', { params }).then(r => r.data)

export const createIssueNote = (data: CreateIssueNoteRequest) =>
  apiClient.post<IssueNoteDetail>('/inventory/issue-notes', data).then(r => r.data)

export const confirmIssueNote = (id: string) =>
  apiClient.post<IssueNoteDetail>(`/inventory/issue-notes/${id}/confirm`).then(r => r.data)

// ── POs (for GRN linkage — queries procurement API) ───────────────────────────

export const listIssuedPOs = (supplierId: string) =>
  apiClient
    .get('/procurement/purchase-orders', { params: { status: 'ISSUED', supplierId, size: 100 } })
    .then(r => r.data)
