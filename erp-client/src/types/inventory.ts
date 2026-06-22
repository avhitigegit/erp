export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface ItemCategory {
  id: string
  parentId: string | null
  code: string
  name: string
  status: string
}

export interface ItemListItem {
  id: string
  code: string
  name: string
  categoryId: string | null
  categoryName: string | null
  unitOfMeasure: string
  reorderLevel: number | null
  averageCost: number
  status: string
}

export interface CreateItemRequest {
  code: string
  name: string
  categoryId?: string
  unitOfMeasure: string
  reorderLevel?: number
}

export interface Store {
  id: string
  code: string
  name: string
  type: string
  projectSiteId: string | null
  status: string
}

export interface StockBalanceItem {
  itemId: string
  itemCode: string
  itemName: string
  categoryName: string | null
  unitOfMeasure: string
  storeId: string
  storeName: string
  qtyOnHand: number
  avgCost: number
  totalValue: number
  reorderLevel: number | null
}

export interface StockLedgerEntry {
  id: string
  itemId: string
  storeId: string
  transactionDate: string
  docType: string
  docId: string
  docNumber: string | null
  qtyIn: number
  qtyOut: number
  unitCost: number
  runningBalance: number
  runningAvgCost: number
  notes: string | null
}

export interface GrnSummary {
  id: string
  grnNumber: string
  poId: string | null
  poNumber: string | null
  supplierId: string
  supplierName: string
  storeId: string
  storeName: string
  receivedDate: string
  status: string
  createdAt: string
}

export interface GrnLineDetail {
  id: string
  poLineId: string | null
  itemId: string
  itemName: string
  itemCode: string
  unitOfMeasure: string
  qtyReceived: number
  unitCost: number
  lineTotal: number
  discrepancyNote: string | null
  lineNumber: number
}

export interface GrnDetail {
  id: string
  grnNumber: string
  poId: string | null
  poNumber: string | null
  supplierId: string
  supplierName: string
  storeId: string
  storeName: string
  receivedDate: string
  status: string
  notes: string | null
  createdAt: string
  lines: GrnLineDetail[]
}

export interface CreateGrnRequest {
  poId?: string
  supplierId: string
  storeId: string
  receivedDate: string
  notes?: string
  lines: Array<{
    poLineId?: string
    itemId: string
    qtyReceived: number
    unitCost: number
    discrepancyNote?: string
  }>
}

export interface IssueNoteSummary {
  id: string
  issueNumber: string
  storeId: string
  storeName: string
  issuedToType: string
  issuedToLabel: string
  purpose: string
  issuedDate: string
  status: string
  createdAt: string
}

export interface IssueNoteLineDetail {
  id: string
  itemId: string
  itemName: string
  itemCode: string
  unitOfMeasure: string
  quantity: number
  unitCost: number
  lineTotal: number
  lineNumber: number
}

export interface IssueNoteDetail {
  id: string
  issueNumber: string
  storeId: string
  storeName: string
  issuedToType: string
  issuedToId: string | null
  issuedToLabel: string
  purpose: string
  issuedDate: string
  status: string
  createdAt: string
  lines: IssueNoteLineDetail[]
}

export interface CreateIssueNoteRequest {
  storeId: string
  issuedToType: string
  issuedToId?: string
  issuedToLabel: string
  purpose: string
  issuedDate: string
  lines: Array<{
    itemId: string
    quantity: number
    unitCost: number
  }>
}
