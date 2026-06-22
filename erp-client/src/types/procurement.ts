export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface ProjectSite {
  id: string
  companyId: string
  code: string
  name: string
  type: string
  status: string
}

export interface Item {
  id: string
  code: string
  name: string
  unitOfMeasure: string
  categoryName: string | null
  status: string
}

export interface SupplierListItem {
  id: string
  code: string
  name: string
  contactPerson: string | null
  phone: string | null
  email: string | null
  paymentTerms: string
  outstandingBalance: number
  status: string
}

export interface Supplier {
  id: string
  companyId: string
  code: string
  name: string
  contactPerson: string | null
  phone: string | null
  email: string | null
  address: string | null
  paymentTerms: string
  creditLimit: number | null
  creditDays: number | null
  outstandingBalance: number
  ratingNotes: string | null
  status: string
  createdAt: string
  updatedAt: string
}

export interface CreateSupplierRequest {
  code: string
  name: string
  contactPerson?: string
  phone?: string
  email?: string
  address?: string
  paymentTerms?: string
  creditLimit?: number
  creditDays?: number
  ratingNotes?: string
}

export interface UpdateSupplierRequest {
  name?: string
  contactPerson?: string
  phone?: string
  email?: string
  address?: string
  paymentTerms?: string
  creditLimit?: number
  creditDays?: number
  ratingNotes?: string
  status?: string
}

export interface PRSummary {
  id: string
  prNumber: string
  requesterId: string
  projectSiteId: string | null
  neededBy: string
  purpose: string
  status: string
  createdAt: string
}

export interface PRLineDetail {
  id: string
  itemId: string
  quantity: number
  unitOfMeasure: string
  estimatedUnitPrice: number | null
  notes: string | null
  lineNumber: number
}

export interface PRDetail {
  id: string
  companyId: string
  prNumber: string
  requesterId: string
  projectSiteId: string | null
  neededBy: string
  purpose: string
  status: string
  approvalInstanceId: string | null
  notes: string | null
  createdAt: string
  updatedAt: string
  lines: PRLineDetail[]
}

export interface CreatePRRequest {
  projectSiteId?: string
  neededBy: string
  purpose: string
  notes?: string
  lines: Array<{
    itemId: string
    quantity: number
    unitOfMeasure: string
    estimatedUnitPrice?: number
    notes?: string
  }>
}

export interface QuotationLine {
  id: string
  prLineId: string
  unitPrice: number
  remarks: string | null
}

export interface Quotation {
  id: string
  companyId: string
  requisitionId: string
  supplierId: string
  supplierName: string
  quoteDate: string
  validityDate: string | null
  paymentTerms: string
  creditDays: number | null
  notes: string | null
  status: string
  createdAt: string
  lines: QuotationLine[]
}

export interface ComparisonQuotation {
  quotationId: string
  supplierId: string
  supplierName: string
  unitPrice: number
  isLowest: boolean
  paymentTerms: string
  creditDays: number | null
}

export interface ComparisonLine {
  prLineId: string
  itemId: string
  itemName: string
  uom: string
  requiredQty: number
  quotations: ComparisonQuotation[]
}

export interface QuotationComparison {
  requisitionId: string
  prNumber: string
  lines: ComparisonLine[]
}

export interface POLine {
  id: string
  prLineId: string | null
  itemId: string
  quantityOrdered: number
  quantityReceived: number
  unitPrice: number
  lineTotal: number
  unitOfMeasure: string
  lineNumber: number
}

export interface POSummary {
  id: string
  poNumber: string
  supplierId: string
  supplierName: string
  totalAmount: number
  status: string
  isDirectPurchase: boolean
  orderDate: string
  createdAt: string
}

export interface PODetail {
  id: string
  companyId: string
  poNumber: string
  supplierId: string
  supplierName: string
  requisitionId: string | null
  quotationId: string | null
  paymentType: string
  creditDays: number | null
  orderDate: string
  expectedDeliveryDate: string | null
  totalAmount: number
  isDirectPurchase: boolean
  status: string
  notes: string | null
  createdAt: string
  updatedAt: string
  lines: POLine[]
}
