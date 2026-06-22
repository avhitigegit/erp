# ERP Development Guide — Resources & Mining (Pvt) Ltd

**Stack:** Java 21 · Spring Boot 3.4.1 · Spring Modulith · PostgreSQL 16 · React 19 · Vite · TypeScript · Tailwind CSS v4

**Brand colour:** `#B8732F` (copper)  
**Default credentials:** `admin` / `Admin@1234`

---

## How to Use This Guide

Each module section follows the same structure:

1. **Screen inventory** — every page, its route, all fields/columns/filters/modals/buttons/status flows, and business rules extracted directly from the approved client prototype
2. **Backend checklist** — DB tables, REST endpoints, service logic, journal integrations, and document sequences to implement
3. **Frontend checklist** — TypeScript types, API functions, React pages, Zod schemas, and UX behaviours to implement

Work through modules in the order listed; later modules depend on earlier ones.

---

## Document Sequences

| Document | Prefix pattern |
|----------|---------------|
| Purchase Requisition | `PR/PR-YYYY-####` |
| Quotation | `QT/QT-YYYY-####` |
| Purchase Order | `PO/PO-YYYY-####` |
| Goods Receipt Note | `GRN/GRN-YYYY-####` |
| Issue Note | `ISN/ISN-YYYY-####` |
| Petty Cash Voucher | `PCH/PCH-YYYY-####` |
| Stock Transfer | `TRF/TRF-YYYY-####` |
| Stock Adjustment | `ADJ/ADJ-YYYY-####` |
| Employee | `EMPLOYEE/EMP-####` |
| Salary Advance | `ADV/ADV-YYYY-####` |
| Leave Request | `LV/LV-YYYY-####` |
| Payroll Run | `PAYROLL_RUN` |

---

## System GL Accounts

| Code | Name | Type | System |
|------|------|------|--------|
| 1100 | Cash in Hand | Asset | ✓ |
| 1110 | Bank Account | Asset | ✓ |
| 1200 | Inventory Stock | Asset | ✓ |
| 1300 | Prepaid Expenses | Asset | ✓ |
| 2100 | Accounts Payable | Liability | ✓ |
| 2200 | EPF Payable | Liability | ✓ |
| 2210 | ETF Payable | Liability | ✓ |
| 3100 | Retained Earnings | Equity | ✓ |
| 5100 | Procurement Expense | Expense | ✓ |
| 5200 | Petty Cash Expense | Expense | ✓ |
| 5300 | Payroll Expense | Expense | ✓ |
| 5400 | Site Operations Expense | Expense | ✓ |
| 5500 | Vehicle & Fuel Expense | Expense | — |
| 5600 | Office & Admin Expense | Expense | — |

---

## Journal Posting Rules

| Source | DR | CR |
|--------|----|----|
| GRN (Cash payment) | 1200 Inventory | 1100 Cash in Hand |
| GRN (Credit payment) | 1200 Inventory | 2100 Accounts Payable |
| Issue Note | 5400 Site Operations | 1200 Inventory |
| Petty Cash voucher | 5200 Petty Cash Exp | 1100 Cash in Hand |
| Supplier Payment | 2100 Accounts Payable | 1110 Bank Account |
| Payroll posting | 5300 Payroll Expense | 2200 EPF Payable + 2210 ETF Payable + 1110 Bank |
| Bank Adjustment | (manual) | (manual) |

---

## Module 1 — Authentication

### Screen: Login
**Route:** `/login`

| Element | Detail |
|---------|--------|
| Company name | "Resources & Mining (Pvt) Ltd" — top of card |
| Username field | Required; label "Username" |
| Password field | Required; label "Password"; masked |
| Submit button | "Sign In" — copper (`#B8732F`) |
| Error message | Inline below form |

**Business rules:**
- Default admin: `admin` / `Admin@1234`
- JWT issued on success; stored in `localStorage` as `access_token`
- User profile stored in `sessionStorage` as `user`
- Redirect to `/` (dashboard) on success; redirect to `/login` if unauthenticated

### Backend Checklist — Auth

- [x] `POST /auth/login` — validate credentials, return `{ accessToken, user: { id, username, fullName, email, roles } }`
- [x] `POST /auth/refresh` — rotate token
- [x] `GET /auth/me` — return current user
- [x] JWT filter on all protected routes
- [x] `@HasPermission("module:action")` AOP aspect

### Frontend Checklist — Auth

- [x] `authStore` (Zustand) — `accessToken`, `user`, `login()`, `logout()`
- [x] `LoginPage.tsx` — react-hook-form + zod validation
- [x] `ProtectedRoute.tsx` — redirects to `/login` if not authenticated
- [x] Axios interceptor — attaches `Authorization: Bearer <token>`

---

## Module 2 — Dashboard

### Screen: Dashboard
**Route:** `/`

#### Management Dashboard (default for admin / finance / management roles)

| Widget | Detail |
|--------|--------|
| 4 KPI stat cards | Total Spend This Month · Active Suppliers · Open POs · Items Below Reorder |
| Monthly Spend bar chart | X = month, Y = LKR spend; last 6 months |
| Spend by Category donut | Pie slices per expense category |
| Spend by Project bar chart | Per project site |
| Budget vs Actual grouped bar | Budget bar vs Actual bar per category |
| Top 5 Supplier Payables table | Supplier · Outstanding · Due Date |
| Recent Activity feed | Last 8 document events |

#### Procurement Dashboard

| Widget | Detail |
|--------|--------|
| KPI cards | Open PRs · Pending Quotations · Active POs · This Month Spend |
| PR by Status donut | Pending / Approved / Rejected / Draft |
| Top Spend by Item bar chart | Item name vs amount |

#### Inventory Dashboard

| Widget | Detail |
|--------|--------|
| KPI cards | Total SKUs · Low Stock Items · Total Stock Value · Pending GRNs |
| Stock by Store bar chart | Store vs total value |
| Low Stock items table | Item · Qty · Reorder Level |

#### Finance Dashboard

| Widget | Detail |
|--------|--------|
| KPI cards | Cash Position · Outstanding Payables · Petty Cash Floats · Budget Variance |
| Supplier Ageing cards | 0-30d / 31-60d / 61-90d / 90+ days amounts |

#### HR Dashboard

| Widget | Detail |
|--------|--------|
| KPI cards | Total Employees · On Leave Today · Pending Approvals · This Month Payroll |
| Payroll by Site bar chart | Site vs net pay |

**Business rules:**
- Role-based dashboard routing: management/admin → Management; procurement → Procurement; inventory → Inventory; finance → Finance; hr → HR
- Charts support click-to-drill-down modal showing raw data table

### Backend Checklist — Dashboard

- [x] 5 materialized views: `mv_monthly_spend_by_category`, `mv_spend_by_project_site`, `mv_supplier_ageing_snapshot`, `mv_stock_valuation`, `mv_payroll_cost_by_site`
- [x] `GET /dashboard/management` — 4 KPI values + 5 chart datasets
- [x] `GET /dashboard/procurement` — procurement KPIs + chart data
- [x] `GET /dashboard/inventory` — inventory KPIs + low-stock table
- [x] `GET /dashboard/finance` — cash position, payables ageing, budget variance
- [x] `GET /dashboard/hr` — headcount, leave today, payroll this month
- [x] `POST /platform/admin/refresh-dashboards` — CONCURRENTLY refresh all 5 MVs (requires `platform:admin` permission)
- [x] `@Scheduled` nightly refresh at 02:00
- [x] Excel export endpoints on each dashboard controller

### Frontend Checklist — Dashboard

- [x] `src/types/dashboard.ts` — all DTO types
- [x] `src/api/dashboard.ts` — 5 fetch functions
- [x] `src/components/dashboard/StatCard.tsx`
- [x] `src/components/dashboard/DonutChart.tsx` (Recharts PieChart, click → DrillDownModal)
- [x] `src/components/dashboard/BarChart.tsx` (Recharts BarChart, click → DrillDownModal)
- [x] `src/components/dashboard/DrillDownModal.tsx`
- [x] `src/components/dashboard/LoadingSkeleton.tsx`
- [x] `src/pages/DashboardPage.tsx` — role-based branch to sub-dashboard component

---

## Module 3 — Approvals

### Screen: Approvals
**Route:** `/approvals`

#### Summary chips (top of page)
| Chip | Count |
|------|-------|
| Purchase Requisitions | 4 pending |
| Petty Cash Vouchers | 2 pending |
| Stock Adjustments | 1 pending |

#### Pending Approvals Table
| Column | Detail |
|--------|--------|
| Document # | Linked reference |
| Type | PR / Petty Cash / Stock Adjustment badge |
| Description | One-line summary |
| Requested By | User name |
| Date | Submission date |
| Amount | Estimated amount (LKR) |
| Actions | **Approve** (green) · **Reject** (red) |

#### Approval History Table
| Column | Detail |
|--------|--------|
| Document # | |
| Type | |
| Decision | Approved (green) / Rejected (red) badge |
| Decided By | |
| Date | |
| Reason | Shown only for rejections |

#### Reject Modal
| Field | Detail |
|-------|--------|
| Reason | Textarea — **required** |
| Confirm Reject button | Submits rejection |

**Business rules:**
- Approve and Reject actions call the platform approval engine
- Rejection reason is mandatory before the reject button becomes active
- Only users with the matching `approve` permission for each document type can act
- Approved documents automatically transition to their next workflow status

### Backend Checklist — Approvals

- [x] `GET /approvals/pending` — returns list of pending approval requests across all modules, filtered by caller's permissions
- [x] `POST /approvals/{id}/approve` — marks approved, fires domain event to transition document status
- [x] `POST /approvals/{id}/reject` — requires `reason` body field; marks rejected
- [x] `GET /approvals/history` — paginated history with decision, decided-by, timestamp, reason
- [x] Approval engine: `ApprovalRequest` entity with `status` (PENDING / APPROVED / REJECTED), `documentType`, `documentId`, `requestedBy`, `decidedBy`, `reason`, `decidedAt`
- [x] Event publishing: `ApprovalDecisionEvent` consumed by each module's `@ApplicationModuleListener`

### Frontend Checklist — Approvals

- [x] `src/pages/ApprovalsPage.tsx`
- [x] Summary chips showing counts per document type
- [x] Pending approvals table with Approve / Reject buttons
- [x] Reject modal with required reason textarea and validation
- [x] Approval history table below
- [x] Permission-filtered display (only show rows the user can act on)

---

## Module 4 — Administration

### Screen: Users
**Route:** `/admin/users`

#### Table Columns
| Column | Detail |
|--------|--------|
| Username | Monospace |
| Full Name | |
| Email | |
| Roles | Comma-separated role badges |
| Status | Active / Inactive badge |
| Actions | **Edit Roles** button |

#### Add User Modal
| Field | Required | Detail |
|-------|----------|--------|
| Username | ✓ | |
| Full Name | ✓ | |
| Email | ✓ | |
| Password | ✓ | Masked |
| Roles | ✓ | Multi-checkbox list of all roles |

**Business rules:**
- Cannot delete the last admin user
- Role changes take effect on next login

### Screen: Roles
**Route:** `/admin/roles`

#### Two-pane layout
- **Left pane:** list of roles with Edit button per row
- **Right pane:** permissions panel for selected role (appears when a role is selected)

#### Permission Groups
| Group | Sample Permissions |
|-------|--------------------|
| Platform | platform:admin, platform:view_audit |
| Procurement | procurement:create_pr, procurement:approve_pr, procurement:create_po, procurement:manage_suppliers |
| Inventory | inventory:receive_grn, inventory:issue_stock, inventory:transfer_stock, inventory:adjust_stock |
| Finance | finance:manage_accounts, finance:approve_petty_cash, finance:record_payment, finance:manage_budgets |
| HR | hr:manage_employees, hr:approve_leave, hr:run_payroll, hr:manage_advances |

#### Add Role Modal
| Field | Required |
|-------|----------|
| Role Name | ✓ |
| Description | — |

**Business rules:**
- System Admin role cannot be deleted
- Permission changes are propagated in real time (no re-login required for permission changes)

### Screen: Project Sites
**Route:** `/admin/sites`

#### Site Cards Grid
Each card displays: Site Code · Name · Type badge · Location · Status · Active stores count

#### Add Project Site Modal
| Field | Required | Detail |
|-------|----------|--------|
| Site Code | ✓ | e.g. `RAT-A` |
| Site Name | ✓ | |
| Type | ✓ | Exploration / Project / Office / Vehicle Fleet |
| Location | ✓ | |
| Status | ✓ | Active / Inactive |

### Screen: System Settings
**Route:** `/admin/settings`

#### Section 1 — Payroll & Statutory
| Setting | Default |
|---------|---------|
| EPF Employee Rate | 8% |
| EPF Employer Rate | 12% |
| ETF Rate | 3% |

#### Section 2 — Procurement Thresholds
| Setting | Default |
|---------|---------|
| Direct Purchase Limit (no PR required) | LKR 25,000 |
| Petty Cash Float Maximum | LKR 50,000 |

#### Section 3 — Finance
| Setting | Default |
|---------|---------|
| Financial Year Start Month | January |
| Default Currency | LKR |

#### Section 4 — Document Sequences
Table showing Sequence Name · Current Value · Prefix · read-only (managed by system)

#### Section 5 — Notifications
Toggle switches for email notifications per event type

### Backend Checklist — Administration

- [x] `GET/POST /admin/users` — list all users, create user
- [x] `PUT /admin/users/{id}` — edit user (roles, status)
- [x] `GET /admin/roles` — list all roles with their permissions
- [x] `POST /admin/roles` — create role
- [x] `PUT /admin/roles/{id}` — update role name + permissions
- [x] `DELETE /admin/roles/{id}` — delete non-system role
- [x] `GET/POST /admin/sites` — list/create project sites
- [x] `PUT /admin/sites/{id}` — update site
- [x] `GET /admin/settings` — return all settings as key/value map
- [x] `PUT /admin/settings` — batch update settings
- [x] Settings stored in `platform.app_setting` table (key, value, updatable)
- [x] `PlatformApi.getSetting(key)` used by other modules (EPF/ETF rates, thresholds)

### Frontend Checklist — Administration

- [x] `src/pages/admin/UsersPage.tsx` — table, Add User modal, Edit Roles modal
- [x] `src/pages/admin/RolesPage.tsx` — two-pane roles/permissions layout
- [x] `src/pages/admin/SitesPage.tsx` — card grid, Add Site modal
- [x] `src/pages/admin/SettingsPage.tsx` — 5 sections with save per section or global Save
- [x] Zod schemas for each form
- [x] `useSettings` hook wrapping `GET/PUT /admin/settings`

---

## Module 5 — Procurement

### Screen: Suppliers
**Route:** `/procurement/suppliers`

#### Summary Stats (top row)
Total Suppliers · Active · Total Outstanding Balance

#### Filter Bar
| Filter | Type |
|--------|------|
| Search | Text (name / code) |
| Status | Select (All / Active / Inactive) |
| City | Select |

#### Table Columns
| Column | Detail |
|--------|--------|
| Supplier Code | Monospace purple badge |
| Supplier Name | |
| Contact Person | |
| Phone | |
| City | |
| Payment Terms | Cash / Credit badge |
| Credit Days | Numeric (shown for credit suppliers) |
| Outstanding (LKR) | Current payable balance |
| Status | Active (green) / Inactive (gray) |
| Actions | **View** · **Edit** |

#### Add / Edit Supplier Modal
| Field | Required | Detail |
|-------|----------|--------|
| Supplier Code | ✓ | Auto-generated or manual |
| Supplier Name | ✓ | |
| Contact Person | — | |
| Phone | ✓ | |
| Email | — | |
| City | — | |
| Payment Terms | ✓ | Cash / Credit |
| Credit Days | — | Shown when Credit |
| Address | — | Textarea |

### Screen: Purchase Requisitions List
**Route:** `/procurement/requisitions`

#### Status Filter Tabs
All · Draft · Pending Approval · Approved · Rejected · Closed

#### Table Columns
| Column | Detail |
|--------|--------|
| PR Number | `PR-YYYY-####` monospace |
| Date | |
| Requester | User name |
| Site | Project site |
| Purpose | One-line text |
| Est. Amount | LKR |
| Status | Colour-coded badge |
| Actions | **View** |

### Screen: New Purchase Requisition
**Route:** `/procurement/requisitions/new`

#### Header Fields
| Field | Required | Detail |
|-------|----------|--------|
| Site | ✓ | Select from active project sites |
| Needed By | ✓ | Date picker |
| Purpose | ✓ | Text — reason for procurement |

#### Line Items Table (dynamic)
| Column | Required | Detail |
|--------|----------|--------|
| # | — | Auto row number |
| Item | ✓ | Catalogue search (ItemPicker autocomplete) |
| UOM | — | Auto-filled from item |
| Quantity | ✓ | Numeric |
| Est. Unit Price | — | Numeric |
| Est. Total | — | Calculated |
| Notes | — | Free text |

**Actions:** Save Draft · Submit for Approval · Remove row · Add row

**Business rules:**
- Minimum 1 line item before submission
- Estimated amount = sum of all line totals
- Submissions enter the approval engine with type `PR`
- If total ≤ LKR 25,000 (Direct Purchase threshold from settings), PR can bypass quotation stage

### Screen: Purchase Requisition Detail
**Route:** `/procurement/requisitions/:id`

#### Sections
1. **PR Header** — Number, Date, Status badge, Requester, Site, Purpose, Est. Amount
2. **Approval Timeline** — vertical stepper showing each approval step with actor, decision, timestamp, reason (if rejected)
3. **Line Items** — read-only table of requested items
4. **Quotation Comparison** (shown when Approved and quotations exist):
   - Grid: Item rows × Supplier columns
   - LOWEST badge on cheapest supplier column per item
   - Delivery Lead Time row
   - Payment Terms row
   - Non-lowest selection requires justification text
   - Recommendation text section
   - **Select Quotation** button (triggers PO creation prompt)
   - **Print Report** button

**Modals:**
- **Add Quotation Modal**: PR Reference (readonly) · Supplier* · Quote Date* · Validity Date* · Payment Terms* · Delivery Lead Time · Notes · Line Items (Item, Qty, Unit Price, Remarks)
- **Generate PO**: creates PO from selected quotation; shows supplier + total

**Actions:** Submit for Approval (if Draft) · Cancel PR · Add Quotation (if Approved) · Generate PO

### Screen: Quotations
**Route:** `/procurement/quotations`

#### Summary Stats
Total Quotations · Under Review · Selected · Total Value

#### Filters
| Filter | Options |
|--------|---------|
| PR Reference | Text |
| Supplier | Select |
| Status | Active / Selected / Not Selected / Under Review |

#### Table Columns
| Column | Detail |
|--------|--------|
| Quotation # | `QT-YYYY-####` |
| PR Reference | Linked |
| Supplier | |
| Quote Date | |
| Validity | Date |
| Total Amount | LKR |
| Payment Terms | Cash / Credit badge |
| Status | Colour badge |
| Actions | **View** (Selected/Not Selected) · **Compare** (Under Review/Active) |

#### Comparison Panel
Triggered from PR Detail or Quotations page. Shows:
- Items × Suppliers side-by-side grid
- `LOWEST` green badge on cheapest column per item row
- Delivery Lead Time row
- Payment Terms row
- Recommendation text
- **Select Quotation** button
- **Print Report** button

#### New Quotation Modal
| Field | Required | Detail |
|-------|----------|--------|
| PR Reference | ✓ | Select from approved PRs without quotation |
| Supplier | ✓ | |
| Quote Date | ✓ | |
| Validity Date | ✓ | |
| Payment Terms | ✓ | Cash / Credit |
| Delivery Lead Time | — | Days |
| Notes | — | |
| Line Items | ✓ | Item · Qty · Unit Price · Remarks per row |

### Screen: Purchase Orders
**Route:** `/procurement/purchase-orders`

#### Filters
| Filter | Options |
|--------|---------|
| Supplier | Select |
| Status | Draft / Issued / Partially Received / Received / Cancelled / Closed |

#### Table Columns
| Column | Detail |
|--------|--------|
| PO Number | `PO-YYYY-####` |
| Date | |
| Supplier | |
| Expected Delivery | Date |
| Total | LKR |
| Payment Type | Cash (amber) / Credit (purple) badge |
| Status | Colour badge |
| Actions | **View** |

#### PO Detail
Sections: PO Header · Supplier Info · Line Items table · GRN history · Issue / Cancel buttons

#### New Direct Purchase Modal
(For purchases under threshold — no PR required)

| Field | Required | Detail |
|-------|----------|--------|
| Supplier | ✓ | |
| Payment Type | ✓ | Cash / Credit |
| Order Date | ✓ | |
| Expected Delivery | ✓ | Date |
| Credit Days | — | Shown when Credit |
| Notes | — | |
| Line Items | ✓ | Description · Unit · Qty · Unit Price · Total (row-calculated) |

**Business rules:**
- PO from Quotation: pre-populated from selected quotation
- PO Direct Purchase: bypasses PR/quotation for amounts ≤ threshold
- Status flow: Draft → Issued → Partially Received → Received → Closed
- Cancellation only allowed when Draft or Issued
- GRN receipt moves PO to Partially Received or Received depending on quantities

### Backend Checklist — Procurement

- [x] `procurement.supplier` table (code, name, contact, phone, email, city, payment_terms, credit_days, status)
- [x] `procurement.purchase_requisition` + `procurement.pr_line` tables
- [x] `procurement.quotation` + `procurement.quotation_line` tables
- [x] `procurement.purchase_order` + `procurement.po_line` tables
- [x] `GET/POST /procurement/suppliers`
- [x] `GET/PUT /procurement/suppliers/{id}`
- [x] `GET/POST /procurement/requisitions`
- [x] `GET/PUT /procurement/requisitions/{id}`
- [x] `POST /procurement/requisitions/{id}/submit` — enters approval engine
- [x] `POST /procurement/requisitions/{id}/cancel`
- [x] `GET/POST /procurement/quotations`
- [x] `GET /procurement/quotations/{id}`
- [x] `POST /procurement/quotations/{id}/select` — selects winning quotation
- [x] `GET/POST /procurement/purchase-orders`
- [x] `GET /procurement/purchase-orders/{id}`
- [x] `POST /procurement/purchase-orders/{id}/issue`
- [x] `POST /procurement/purchase-orders/{id}/cancel`
- [x] `GET /procurement/items` — catalogue search for ItemPicker
- [x] Approval engine integration: PR submission posts `ApprovalRequest` of type `PR`
- [x] Document sequences: PR, QT, PO via `PlatformApi.nextDocumentNumber()`
- [x] `SupplierBalancePort` interface in root package for cross-module access by Finance

### Frontend Checklist — Procurement

- [x] `src/types/procurement.ts` — Supplier, PR, PRLine, Quotation, QuotationLine, PO, POLine types
- [x] `src/api/procurement.ts` — all fetch/mutation functions
- [x] `src/hooks/procurement/index.ts` — all TanStack Query hooks
- [x] `SupplierListPage.tsx` — table + filters + Add/Edit modals
- [x] `PRListPage.tsx` — status tabs + table
- [x] `PRCreatePage.tsx` — header form + dynamic line items + ItemPicker autocomplete
- [x] `PRDetailPage.tsx` — header · approval timeline · line items · quotation comparison · Add Quotation modal · Generate PO
- [x] `QuotationListPage.tsx` — stats + filters + table + New Quotation modal
- [x] `POListPage.tsx` — status tabs + table
- [x] `PODetailPage.tsx` — PO details + GRN history + Issue/Cancel actions
- [x] Quotation comparison grid with LOWEST badge highlighting
- [x] Non-lowest supplier selection requires justification input

---

## Module 6 — Inventory

### Screen: Items & Categories
**Route:** `/inventory/items`

#### Summary Stats
Total · Active · Categories count · Low Stock count

#### Tab 1: Items Table
| Column | Detail |
|--------|--------|
| Item Code | `ITM-###` purple monospace |
| Name | |
| Category | Colour badge |
| UOM | |
| Reorder Level | |
| Avg Cost | LKR |
| Status | Active / Inactive |
| Actions | **Edit** |

#### Tab 2: Categories Tree
Hierarchical tree view. Top-level categories with sub-categories:
- Consumables → Cement & Aggregates, Steel & Metals
- Tools
- Fuel
- Safety Gear
- Spare Parts
- Office Supplies

**Per row:** Edit button  
**Footer:** Add Category button

#### Add Item Modal
| Field | Required | Detail |
|-------|----------|--------|
| Item Code | ✓ | Auto or manual |
| Item Name | ✓ | |
| Category | ✓ | Select from category tree |
| UOM | ✓ | Unit of Measure (e.g. Bag, Ltr, Kg, Cu.M) |
| Reorder Level | — | Numeric |
| Standard Unit Cost (LKR) | — | |
| Description | — | |

#### Add/Edit Category Modal
| Field | Required |
|-------|----------|
| Category Name | ✓ |
| Parent Category | — (creates sub-category) |

**Sample items reference (12 items in prototype):**
ITM-001 Portland Cement (Bag) · ITM-002 Diesel Fuel (Ltr) · ITM-003 Safety Helmet · ITM-004 Hydraulic Oil · ITM-005 Steel Rebar 12mm · ITM-006 PPE Safety Vest · ITM-007 Drill Bits Set · ITM-008 Blasting Cable 100m · ITM-009 Engine Oil 5L · ITM-010 Sand Cu.M · ITM-011 Gravel 20mm · ITM-012 Water Pump Gasket

### Screen: Stores
**Route:** `/inventory/stores`

#### Summary Stats
Total Stores · Total SKUs · Total Stock Value (LKR) · Site Stores count

#### Store Cards Grid
Each card shows:
- Top border colour (Head Office = copper, Site stores = blue/purple)
- Store Code (e.g. `STR-HO-001`) · Store Name
- Type badge (Head Office / Site Store)
- Status: Active
- Location
- Storekeeper name
- Item count + Value summary
- **View Stock Balance** button · **View Ledger** button

#### Add Store Modal
| Field | Required | Detail |
|-------|----------|--------|
| Store Code | ✓ | |
| Store Name | ✓ | |
| Store Type | ✓ | Head Office / Site Store |
| Project Site | — | Shown only when Site Store; disabled for Head Office |
| Address | ✓ | |
| Storekeeper Name | — | |

**Sample stores:** STR-HO-001 Head Office Store · STR-RAT-A Ratnapura Site A · STR-BAL-01 Balangoda Site

### Screen: Stock Balance
**Route:** `/inventory/stock`

#### Store Selector Tabs
3 buttons (one per store); active tab = copper background

#### Stock Value Summary Card
Per-store amounts + **Export to Excel** button

#### Filters
| Filter | Detail |
|--------|--------|
| Search | Item code or name |
| Category | Select from category list |

#### Table Columns
| Column | Detail |
|--------|--------|
| Item Code | |
| Name | |
| Category | |
| UOM | |
| Qty on Hand | |
| Reorder Level | |
| Avg Cost | LKR |
| Total Value | Qty × Avg Cost |
| Alert | ⚠ LOW amber badge when Qty ≤ Reorder Level |

**Business rules:**
- Rows with Qty ≤ Reorder Level: amber background + left border (`row-low` class)
- Avg Cost uses weighted average costing method
- Stock balance is read-only; changes come through GRN / Issue Note / Transfer / Adjustment

### Screen: New GRN
**Route:** `/inventory/grns/new`

#### Header Fields
| Field | Required | Detail |
|-------|----------|--------|
| Auto-number | — | `GRN-YYYY-####` (displayed, readonly) |
| Status | — | Draft (initial) |
| Supplier | ✓ | Select from supplier list |
| Receiving Store | ✓ | Select from stores |
| Received Date | ✓ | Date picker |
| Link to PO | — | Optional; when selected, auto-populates line items from PO lines |
| Payment Type | ✓ | Radio: Cash / Credit |
| Delivery Note No. | — | Freetext |

#### Line Items Table (dynamic)
| Column | Required | Detail |
|--------|----------|--------|
| # | — | Row number |
| Item | ✓ | Select (catalogue search) |
| Qty Ordered | — | Readonly; auto-filled from PO link |
| Qty Received | ✓ | Numeric |
| Unit Cost (LKR) | ✓ | Numeric |
| Discrepancy Note | — | Free text if Qty Received ≠ Qty Ordered |
| Remove | — | Row delete |

**Running Total:** Subtotal + Total display  
**Actions:** Save Draft · Confirm GRN · Cancel link

#### Recent GRNs Table (below form)
GRN # · Date · PO Ref · Supplier · Store · Total · Payment badge · Status (Draft/Confirmed)

**Business rules:**
- Confirming a GRN: increases stock balances in receiving store; posts journal entry
- Cash GRN: DR 1200 / CR 1100
- Credit GRN: DR 1200 / CR 2100 (creates payable)
- GRN confirmation updates linked PO status (Partially Received or Received)
- Discrepancy note required when Qty Received ≠ Qty Ordered

### Screen: New Issue Note
**Route:** `/inventory/issue-notes/new`

#### Header Fields
| Field | Required | Detail |
|-------|----------|--------|
| Auto-number | — | `ISN-YYYY-####` (readonly) |
| From Store | ✓ | Select store |
| Issue Date | ✓ | Date picker |
| Issued To Type | ✓ | Project Site / Employee / Vehicle / Department |
| Issued To Name | ✓ | Dynamic dropdown based on type selection |

**Issued To Name options by type:**
- Project Site: Ratnapura Site A, Balangoda Site, Colombo Office
- Employee: K. Perera, R. Silva, M. Jayawardena, N. Wickramasinghe, K. Dissanayake
- Vehicle: GAN-1234 Excavator, GAN-5678 Dump Truck, CAB-4521 Land Cruiser, WP-8823 Generator
- Department: Operations, Administration, Finance, HR

#### Line Items Table
| Column | Required | Detail |
|--------|----------|--------|
| Item | ✓ | Select (shows available qty in store) |
| Qty | ✓ | Numeric; real-time warning if Qty > Available |
| Qty Available | — | Readonly; auto-filled on item select |
| Unit Cost | — | Readonly; auto-filled (avg cost) |
| Line Total | — | Calculated |
| Remove | — | Row delete |

**Grand Total display**  
**Actions:** Save Draft · Confirm Issue · Clear

#### Recent Issue Notes (below form)
ISN # · Date · From Store · Issued To · Purpose · Status (Issued/Draft) · View/Edit actions

**Business rules:**
- Confirming reduces stock from source store; posts journal: DR 5400 / CR 1200
- Warning shown if requested qty exceeds available stock (does not block in prototype, but should block in production)
- Issued To captures who/what received the items for audit trail

### Screen: Stock Transfers
**Route:** `/inventory/transfers`

#### Summary Stats
Total · This Month · In Transit count

#### Transfer History Table
| Column | Detail |
|--------|--------|
| Transfer # | `TRF-YYYY-####` |
| Date | |
| From Store | |
| To Store | |
| Items | Count of line items |
| Status | Completed (green) / Voided (gray) |
| Actions | **View** |

#### New Transfer Modal
| Field | Required | Detail |
|-------|----------|--------|
| From Store | ✓ | Select |
| To Store | ✓ | Select; validation — must differ from From Store |
| Transfer Date | ✓ | |
| Line Items | ✓ | Item select (auto-fills unit cost) · Qty to Transfer · Unit Cost (readonly) |

**Business rule note shown in UI:** "Stock deducted from source, added to destination upon completion"

#### View Transfer Modal
Date · Status badge · From Store · To Store · Items table (Name, Qty, Unit Cost, Total) · Total Value row

**Business rules:**
- Transfer deducts stock from source store and adds to destination store on completion
- Voided transfers reverse the stock movement
- From Store and To Store must be different (UI validation)

### Screen: Stock Adjustments
**Route:** `/inventory/adjustments`

**Warning banner:** "Stock adjustments require Finance Manager approval before stock levels are updated"

#### Summary Stats
Total · Pending Approval · Approved · Total Impact (LKR — may be negative)

#### Adjustments Table
| Column | Detail |
|--------|--------|
| ADJ # | `ADJ-YYYY-####` |
| Date | |
| Store | |
| Reason Code | Badge |
| Items | Count |
| Total Impact | LKR; negative in red |
| Status | Pending Approval (amber) / Approved (green) |
| Actions | **View** |

#### Reason Codes
Damage · Loss · Count Correction · Expiry · Other

#### New Adjustment Modal
| Field | Required | Detail |
|-------|----------|--------|
| Store | ✓ | Select |
| Adjustment Date | ✓ | |
| Reason Code | ✓ | Select from reason codes |
| Reason Detail | ✓ | Textarea — mandatory |
| Line Items | ✓ | Item (auto-fills current qty) · Current Qty (readonly) · Qty Change (+/-) · Unit Cost |

**Submit button:** "Submit for Approval" — does NOT immediately update stock

#### View Adjustment Modal
Date · Status · Store · Reason Code · Reason Detail · Total Impact · Line Items (Item, Current Qty, Qty Change with ± colour, Unit Cost, Impact)

**Business rules:**
- Adjustments require Finance Manager approval before stock changes take effect
- Approval via the Approvals module (document type: `STOCK_ADJ`)
- On approval: stock balance updated; journal entry posted (adjustment account)
- Positive Qty Change = stock increase; Negative = stock decrease

### Backend Checklist — Inventory

- [x] `inventory.item` + `inventory.item_category` tables
- [x] `inventory.store` table with `store_type` (HEAD_OFFICE / SITE_STORE) and `project_site_id` FK
- [x] `inventory.stock_balance` table (item_id, store_id, qty_on_hand, avg_cost, total_value)
- [x] `inventory.stock_ledger` table (item_id, store_id, doc_type, doc_ref, qty_in, qty_out, unit_cost, balance_after, created_at)
- [x] `inventory.grn` + `inventory.grn_line` tables
- [x] `inventory.issue_note` + `inventory.issue_note_line` tables
- [x] `inventory.stock_transfer` + `inventory.stock_transfer_line` tables
- [x] `inventory.stock_adjustment` + `inventory.stock_adjustment_line` tables
- [x] `GET/POST /inventory/items`; `PUT /inventory/items/{id}`
- [x] `GET/POST /inventory/items/categories`
- [x] `GET /inventory/stores`; `POST /inventory/stores`
- [x] `GET /inventory/stock` — with store filter; returns stock balance per item
- [x] `GET /inventory/stock/ledger` — item + store + date range filter
- [x] `GET/POST /inventory/grns`; `GET /inventory/grns/{id}`
- [x] `POST /inventory/grns/{id}/confirm` — updates stock, posts journal
- [x] `GET/POST /inventory/issue-notes`; `POST /inventory/issue-notes/{id}/confirm`
- [x] `GET/POST /inventory/transfers`; `POST /inventory/transfers/{id}/void`
- [x] `GET/POST /inventory/adjustments`
- [x] `POST /inventory/adjustments/{id}/submit` — enters approval engine (type `STOCK_ADJ`)
- [x] On `STOCK_ADJ` approval: update stock + post adjustment journal
- [x] Weighted average cost recalculation on each GRN confirmation
- [x] Document sequences: GRN, ISN, TRF, ADJ via `PlatformApi.nextDocumentNumber()`
- [x] `StockBalancePort` interface in root package for cross-module queries

### Frontend Checklist — Inventory

- [x] `src/types/inventory.ts` — Item, Category, Store, StockBalance, GRN, IssueNote, Transfer, Adjustment types
- [x] `src/api/inventory.ts`
- [x] `src/hooks/inventory/index.ts`
- [x] `ItemListPage.tsx` — two tabs (Items / Categories) + Add Item modal + Category tree with Add/Edit
- [x] `StoresPage.tsx` — card grid + Add Store modal
- [x] `StockBalancePage.tsx` — store selector tabs + filters + table with LOW highlighting
- [x] `GrnListPage.tsx` — Recent GRNs table
- [x] `GrnCreatePage.tsx` — header form + PO linker + dynamic line items
- [x] `IssueNoteListPage.tsx`
- [x] `IssueNoteCreatePage.tsx` — issued-to type/name logic + line items with balance hint
- [x] `StockTransfersPage.tsx` — history table + New Transfer modal (with from≠to validation)
- [x] `StockAdjustmentsPage.tsx` — table + New Adjustment modal + View modal
- [x] `StockLedgerPage.tsx` — item + store + date range filter + ledger table
- [x] Real-time stock warning when Qty > Available on Issue Note form
- [x] Amber row highlighting for low-stock items on Stock Balance page

---

## Module 7 — Finance

### Screen: Chart of Accounts
**Route:** `/finance/accounts`

**Info banner:** "System accounts (✓) cannot be deleted"

#### Colour key
Asset (blue) · Liability (red) · Equity (purple) · Expense (amber) · Income (green)

#### Table Columns
| Column | Detail |
|--------|--------|
| Code | Monospace |
| Account Name | |
| Type | Colour badge |
| System | ✓ System / — |
| Active | Active (green) / Inactive (gray) badge |
| Actions | **Edit** only for non-system accounts |

#### Add Account Modal
| Field | Required | Detail |
|-------|----------|--------|
| Account Code | ✓ | Text, max 10 chars |
| Account Type | ✓ | Asset / Liability / Equity / Income / Expense |
| Account Name | ✓ | |
| Parent Account | — | Dropdown of all existing accounts (for sub-account grouping) |
| Is System Account | — | Disabled checkbox — only set by system |

#### Edit Account Modal
| Field | Detail |
|-------|--------|
| Code | Readonly |
| Type | Editable |
| Name | Editable |
| Status | Active / Inactive |
| Delete button | Left side — only visible for non-system accounts |

**Business rules:**
- System accounts (codes 1100–5400) cannot be deleted
- Inactive accounts cannot receive new journal entries
- Account codes must be unique

### Screen: Journals & Trial Balance
**Route:** `/finance/journals`

#### Summary Stats
Entries This Month · Total Debits (LKR) · Total Credits (LKR) · Balance Check ("Balanced")

#### Tab 1: Journal Entries

**Filters:**
| Filter | Detail |
|--------|--------|
| Period | Month picker (YYYY-MM) |
| Source Type | All / GRN / Issue Note / Supplier Payment / Payroll / Petty Cash / Petty Cash Replenishment / Bank / Adjustment |

**Table Columns:**
| Column | Detail |
|--------|--------|
| Entry # | Blue monospace |
| Date | |
| Source Type | Colour-coded badge |
| Description | |
| Debit (LKR) | Teal colour |
| Credit (LKR) | Purple colour |
| Actions | **Detail** button |

**Important note shown in UI:** "Auto-posted entries are read-only. Manual adjustments require an Adjustment journal."  
**Export CSV** button

**Journal Detail Modal:**
Entry # · Date · Source · Description · DR/CR lines table per account · "Entry is balanced" banner

#### Tab 2: Trial Balance
Period selector + **Generate** button + **Export Excel** button  
Banner when generated: "Trial Balance generated, Balanced, Debits = Credits = LKR X"

**Table Columns:**
Code · Account Name · Type · Total Debit · Total Credit · Net Balance  
Footer: Total row + "Ledger is balanced" message

**Business rules:**
- All journal entries are auto-posted by the system (no manual posting)
- Read-only; manual corrections require creating an Adjustment journal via `POST /finance/journals/adjustment`
- Trial Balance is always balanced (enforced by double-entry rules)
- Locked periods prevent new entries

### Screen: Petty Cash
**Route:** `/finance/petty-cash`

#### Float Cards (side by side)

| Card element | Detail |
|-------------|--------|
| Float name | e.g. Site Operations Float |
| Custodian | Employee name |
| Limit | LKR amount (from settings) |
| Balance | LKR amount + percentage progress bar |
| Bar colour | Green if >30%, Red if ≤30% |
| Pending count | Count of pending vouchers |
| Critical warning | "Balance critical — replenishment needed" (shown when ≤30%) |

**Per-float buttons:** New Voucher (copper) · View Vouchers (toggle) · Request Replenishment (red — shown on critical floats)

#### Voucher Table (per float, shown when View Vouchers toggled)
| Column | Detail |
|--------|--------|
| Voucher # | `PCH-YYYY-####` |
| Date | |
| Payee | |
| Category | Colour badge |
| Project Site | |
| Amount | LKR |
| Status | Pending / Approved / Rejected badge |
| Actions | **Approve** + **Reject** (Pending rows) · **View** (others) |

#### Replenishment History Table
Reference (`REP-YYYY-###`) · Float · Date · Amount · Approved By · Payment Method (Cash / Bank Transfer) · Status

#### New Voucher Modal
| Field | Required | Detail |
|-------|----------|--------|
| Date | ✓ | |
| Amount | ✓ | LKR |
| Payee | ✓ | |
| Category | ✓ | Field Operations / Vehicle & Fuel / Office & Admin / Labour / Equipment / Other |
| Project Site | ✓ | Ratnapura Site A / Balangoda Site / Head Office / etc. |
| Description | ✓ | |
| Receipt | — | File upload (image / PDF) |

**Note shown:** "Requires Finance Manager approval"

**Business rules:**
- Vouchers created in Pending status; require Finance Manager approval
- Approval via Approvals module (type: `PETTY_CASH`)
- On approval: DR 5200 / CR 1100; float balance reduced
- When balance ≤ 30% of limit: critical warning shown; Request Replenishment enabled
- Replenishment: DR 1100 / CR (bank account) on processing

### Screen: Accounts Payable
**Route:** `/finance/payables`

#### Ageing Summary Cards (4)
| Band | Label | Border colour |
|------|-------|--------------|
| 0–30 days | Current | Blue |
| 31–60 days | 30 Days | Amber |
| 61–90 days | 60 Days | Orange |
| 90+ days | 90+ Days | Red / Critical |

Each card shows: total outstanding LKR for that band

#### Filters
| Filter | Options |
|--------|---------|
| Supplier | Select |
| Age band | current / 30d / 60d / 90+ |
| Status | Due Soon / Overdue / Open / Partial / Paid |

#### Payables Register Table
| Column | Detail |
|--------|--------|
| Supplier | |
| Invoice Ref | PO reference |
| Invoice Date | |
| Due Date | |
| Amount | LKR |
| Paid | Amount paid so far |
| Outstanding | Remaining |
| Age | Days overdue text |
| Status | Due Soon (amber) / Overdue (red) / Partial (blue) / Open (green) / Paid (gray) |

**Row styling:** `row-overdue` pink background for Overdue rows; `row-paid` gray text for Paid rows

#### Record Payment Modal
| Field | Required | Detail |
|-------|----------|--------|
| Supplier | ✓ | Select |
| Invoice(s) | ✓ | Multi-checkbox list (dynamically loaded per supplier) |
| Payment Date | ✓ | |
| Payment Method | ✓ | Cash / Bank Transfer / Cheque |
| Bank Account | — | Shown for non-Cash — select from 3 bank account options |
| Amount | ✓ | Auto-sums checked invoices; editable for partial |
| Reference No. | — | Cheque number / bank ref |
| Notes | — | |

**Business rules:**
- Payment posts journal: DR 2100 / CR 1110
- Partial payments allowed; payable status becomes Partial
- Multiple invoices can be settled in one payment
- Bank Account selection required for Bank Transfer and Cheque methods

### Screen: Cash & Bank Book
**Route:** `/finance/bank`

#### Account Cards (top)
| Card | Detail |
|------|--------|
| Main Operating Account | Commercial Bank · Balance LKR 2,340,000 · Account: 8001234567 · Unreconciled count badge |
| Petty Cash Book | Cash in hand · Balance LKR 485,000 · Fully reconciled badge |

#### Tab 1: Bank Transactions

**Filters:** Account selector · Date From · Date To · Filter button

**Table Columns:**
| Column | Detail |
|--------|--------|
| Date | |
| Type | Deposit (green) / Withdrawal (red) / Payment (amber) / Receipt (blue) badge |
| Description | |
| Amount (LKR) | Green (+ inflow) / Red (- outflow) |
| Running Balance | |
| Reconciled | Checkbox — toggleable |
| Actions | **View** |

**Footer:** Showing X transactions · Y unreconciled

#### Tab 2: Reconciliation
Amber banner: "X transactions require reconciliation"

**Table:** unreconciled transactions only  
**Actions:** **Mark Reconciled** button per row (turns row gray on click)

#### Record Transaction Modal
| Field | Required | Options |
|-------|----------|---------|
| Date | ✓ | |
| Type | ✓ | Deposit / Withdrawal / Payment / Receipt |
| Account | ✓ | Main Operating Account / Petty Cash Book |
| Amount (LKR) | ✓ | |
| Description | ✓ | |
| Reference | — | e.g. INV-2026-042, PO-2026-091 |

**Business rules:**
- Deposit and Receipt = positive (green)
- Withdrawal and Payment = negative (red)
- Each new manual transaction starts unreconciled
- Running Balance recalculated on entry (prototype shows `—` for new entries; backend must calculate properly)
- Reconciliation marks transactions as matched to bank statement

### Screen: Budgets
**Route:** `/finance/budgets`

#### Summary Stats (4 cards)
Total Annual Budget · YTD Budget (to current month) · YTD Actual · Variance (with over/under label)

#### Year Selector
Toggle buttons: 2024 · 2025 · 2026 (active = copper)  
**New Budget** button

#### Budget Grid Table
Rows = Expense Categories; Columns = Jan–Dec + Annual Total  
**Editable cells:** Click any monthly cell to edit the budget value (inline number input, commit on blur/Enter, cancel on Escape)

**Budget categories (5 from prototype):**
Field Operations · Vehicle & Fuel · Office & Admin · Labour · Equipment

**Footer row:** Monthly Totals (sum of all categories per month)

#### Actual vs Budget Bars (bottom section)
Per category for current month:
- Actual LKR vs Budget LKR text
- Percentage bar (green ≤85% · amber 85–100% · red >100%)
- Shows "Over budget" styling when >100%

#### New Budget Modal
| Field | Required | Detail |
|-------|----------|--------|
| Fiscal Year | ✓ | Select (future years) |
| Budget Name | — | e.g. "FY 2027 Operations Budget" |
| Copy from | — | Start from scratch / Copy from prior year |

**Business rules:**
- Only one budget plan per fiscal year
- Budget values stored per category per month
- Actual values pulled from posted journal entries filtered by expense category GL accounts
- Variance = YTD Budget − YTD Actual (positive = under budget)

### Screen: Financial Periods
**Route:** `/finance/periods`

**Info banner:** "Locking a period prevents any new journal entries from being posted for that month."

#### Table Columns
| Column | Detail |
|--------|--------|
| Year | |
| Month | Numeric |
| Period | e.g. "June 2026" |
| Status | Open (green) / Locked (gray) badge |
| Locked By | User name |
| Locked At | Timestamp |
| Actions | **Lock Period** button (amber, only shown for Open periods) |

**Year Selector:** dropdown (FY 2026 / 2025 / 2024)

**Summary cards:** Open Periods · Locked Periods · Total Periods

**Lock Period action:** Confirm dialog → once locked, status becomes Locked, action cell shows `—`

**Business rules:**
- Locking is irreversible in UI (no unlock shown)
- Locked periods block all new journal entry creation for that month
- Period is auto-created at fiscal year start (one per month)

### Screen: Expense Categories
**Route:** `/finance/expense-categories`

#### Summary Stats
Total Categories · Active · Accounts Mapped count

#### Table Columns
| Column | Detail |
|--------|--------|
| Category Name | Bold |
| Default Account | GL account name |
| Mapped Code | Monospace code badge |
| Status | Active / Inactive |
| Actions | **Edit** |

**Search filter** (top right of table)

**Pre-seeded categories and GL mappings:**
| Category | Default Account |
|----------|----------------|
| Field Operations | 5400 Site Operations Expense |
| Vehicle & Fuel | 5400 Site Operations Expense |
| Office & Admin | 5200 Petty Cash Expense |
| Labour | 5300 Payroll Expense |
| Equipment | 5100 Procurement Expense |
| Other | 5200 Petty Cash Expense |

#### Add Category Modal
| Field | Required | Detail |
|-------|----------|--------|
| Category Name | ✓ | |
| Default Account | ✓ | Select from GL expense accounts (5100/5200/5300/5400/5500/5600) |
| Description | — | |

#### Edit Category Modal
Same fields as Add + Status (Active/Inactive)

**Business rules:**
- Category maps to a GL account for automatic journal posting
- Used by petty cash vouchers (category determines which expense account is debited)
- Budget module uses categories for budget line entries

### Backend Checklist — Finance

- [x] `finance.chart_of_account` table (code, name, type, is_system, is_active, parent_code)
- [x] `finance.journal_entry` + `finance.journal_line` tables
- [x] `finance.petty_cash_float` table (name, custodian, limit, balance)
- [x] `finance.petty_cash_voucher` table (float_id, date, payee, category, project_site, amount, status, receipt_path)
- [x] `finance.petty_cash_replenishment` table
- [x] `finance.supplier_payable` table (supplier_id, po_ref, invoice_date, due_date, amount, paid, status)
- [x] `finance.supplier_payment` + `finance.payment_allocation` tables
- [x] `finance.bank_account` table (name, account_number, bank_name, type: BANK / PETTY_CASH)
- [x] `finance.bank_transaction` table (account_id, date, type, description, amount, reference, is_reconciled)
- [x] `finance.budget` + `finance.budget_line` tables (budget_id, category, month, year, amount)
- [x] `finance.financial_period` table (year, month, status: OPEN / LOCKED, locked_by, locked_at)
- [x] `finance.expense_category` table (name, default_account_code, description, is_active)
- [x] `JournalService.post()` — validates debits = credits, rejects if period is locked
- [x] `GET/POST /finance/accounts`; `PUT /finance/accounts/{id}`; `DELETE /finance/accounts/{id}` (non-system only)
- [x] `GET /finance/journals` — with period + source type filters
- [x] `GET /finance/journals/{id}` — detail with DR/CR lines
- [x] `GET /finance/trial-balance?period=YYYY-MM` — generates on demand
- [x] `GET/POST /finance/petty-cash/floats`; `POST /finance/petty-cash/vouchers`; `GET /finance/petty-cash/vouchers/{floatId}`
- [x] `POST /finance/petty-cash/replenishments`
- [x] `GET /finance/payables` — with filters; ageing calculated from invoice_date + due_date
- [x] `POST /finance/payables/payments` — multi-invoice payment
- [x] `GET /finance/bank/accounts`; `GET /finance/bank/transactions`; `POST /finance/bank/transactions`
- [x] `PUT /finance/bank/transactions/{id}/reconcile`
- [x] `GET/POST /finance/budgets`; `PUT /finance/budgets/{id}/lines` (bulk update monthly values)
- [x] `GET /finance/budgets/{id}/variance` — budget vs actuals comparison
- [x] `GET/POST /finance/periods`; `POST /finance/periods/{id}/lock`
- [x] `GET/POST /finance/expense-categories`; `PUT /finance/expense-categories/{id}`
- [x] Event listeners (`@ApplicationModuleListener`): GrnConfirmedEvent → post GRN journal; IssueNoteConfirmedEvent → post Issue journal; PayrollRunPostedEvent → post Payroll journal
- [x] Period lock check in `JournalService.post()` — throw if period is LOCKED

### Frontend Checklist — Finance

- [x] `src/types/finance.ts` — Account, Journal, JournalLine, PettyCash, Voucher, Payable, BankTransaction, Budget, Period, ExpenseCategory
- [x] `src/api/finance.ts`
- [x] `src/hooks/finance/index.ts` (16 hooks)
- [x] `ChartOfAccountsPage.tsx` — colour-coded table + Add/Edit modals + system account lock
- [x] `JournalsPage.tsx` — two tabs (Journal Entries / Trial Balance); source filter; Detail modal
- [x] `PettyCashPage.tsx` — float cards with progress bars + New Voucher modal + Replenishment history
- [x] `PayablesPage.tsx` — 4 ageing cards + paginated table + Record Payment modal with multi-invoice allocation
- [x] `BankPage.tsx` — account cards + transaction table + reconciliation tab + Record Transaction modal
- [x] `BudgetsPage.tsx` — year selector + inline-editable grid + Actual vs Budget bars + New Budget modal
- [x] `PeriodsPage.tsx` — table with Lock Period confirm dialog + summary cards
- [x] `ExpenseCategoriesPage.tsx` — table + Add/Edit modals

---

## Module 8 — HR & Payroll

### Screen: Employees
**Route:** `/hr/employees`

#### Summary Stats
Total Employees · Active · On Leave

#### Filters
| Filter | Options |
|--------|---------|
| Employee Type | All / Permanent / Contract / Casual Daily |
| Site | All / Head Office / Ratnapura Site A / Balangoda Site |
| Status | All / Active / Inactive |

#### Table Columns
| Column | Detail |
|--------|--------|
| Emp # | `EMP-###` gray monospace |
| Name | Bold |
| Type | Permanent (blue) / Contract (purple) / Casual Daily (orange) badge |
| Designation | |
| Site | |
| Join Date | |
| Status | Active (green) / Inactive (gray) |
| Actions | **View** · **Edit** |

#### Add Employee Modal — 4 sections

**Section 1: Personal Information**
| Field | Required |
|-------|----------|
| Full Name | ✓ |
| NIC Number | ✓ |
| Phone | ✓ |
| Email | — |
| Emergency Contact | — |

**Section 2: Employment Details**
| Field | Required | Detail |
|-------|----------|--------|
| Employee Type | ✓ | Permanent / Contract / Casual Daily |
| Designation | ✓ | |
| Site | ✓ | Select from active sites |
| Join Date | ✓ | |

**Section 3: Payroll**
| Field | Required | Detail |
|-------|----------|--------|
| Basic Salary (LKR/month) | — | Shown for Permanent/Contract |
| Daily Rate (LKR/day) | — | Shown for Casual Daily (replaces Basic Salary) |
| EPF Applicable | — | Yes / No select |

**Section 4: Bank Details**
| Field | Required |
|-------|----------|
| Bank Name | — |
| Branch | — |
| Account Number | — |

**Business rules:**
- Casual Daily employees show Daily Rate field; others show Basic Salary
- EPF applicable defaults to Yes; casual daily workers may not be EPF-eligible
- Employee number auto-generated: `EMP-###`

**Sample employees (15 in prototype):**
EMP-001 Nimal Wickramasinghe (Permanent, Store Manager, Head Office) · EMP-002 Kumara Dissanayake (Permanent, Site Supervisor, Ratnapura Site A) · EMP-003 Priya Jayawardena (Permanent, Finance Officer, HO) · EMP-004 Randika Silva (Contract, Procurement Officer, HO) · EMP-005 Amali Perera (Permanent, HR Manager, HO) · EMP-006 Thilina Bandara (Contract, Site Engineer, Balangoda) · EMP-007 Kamali Rathnayake (Permanent, Accountant, HO) · EMP-008 Dilshan Fernando (Casual Daily, Labourer, Ratnapura) · EMP-009 Suresh Mendis (Casual Daily, Labourer, Ratnapura) · EMP-010 Lakshan De Silva (Contract, Driver, HO) · EMP-011 Ruwan Gunawardena (Permanent, Operations Manager, HO) · EMP-012 Nadeeka Peiris (Casual Daily, Data Entry, HO) · EMP-013 Chathura Pathirana (Contract, Site Technician, Balangoda) · EMP-014 Indunil Wijesinghe (Permanent, Safety Officer, Ratnapura) · EMP-015 Malsha Herath (Contract, Admin Assistant, HO, Inactive)

### Screen: Attendance
**Route:** `/hr/attendance`

#### Controls
| Filter | Options |
|--------|---------|
| Month | Select (June 2026 / May 2026 / April 2026) |
| Site | All Sites / Head Office / Ratnapura Site A / Balangoda Site |

**Topbar actions:** Export (CSV download) · **Save Attendance** (copper)

#### Attendance Grid Layout
- Sticky left columns: Employee Name · Emp #
- Date columns (1–30 or 1–31): each shows date number + day-of-week abbreviation; weekends greyed
- Sticky right column: Totals (P count / L count / A count / HD count)
- Footer row: daily totals per column

#### Status Cells (click to cycle through statuses)
| Code | Label | Colour |
|------|-------|--------|
| P | Present | Green bg |
| A | Absent | Red bg |
| HD | Half Day | Amber bg |
| L | On Leave | Blue bg |
| H | Holiday | Gray bg |
| — | Weekend | Light gray; not clickable |

**Status cycle on click:** Present → Absent → Half Day → On Leave → (back to Present)

**Legend** shown top-right of controls card

**Business rules:**
- Weekends are automatically set and cannot be cycled
- Attendance data feeds into payroll calculation for Casual Daily employees (paid per present day)
- Save Attendance sends bulk POST to backend
- Export generates CSV of the current month/site view

### Screen: Leave Management
**Route:** `/hr/leave`

#### Tab 1: Leave Requests

**Filters:**
| Filter | Options |
|--------|---------|
| Status | All / Pending Approval / Approved / Rejected |
| Employee | Text search |
| Leave Type | All Types / Annual Leave / Sick Leave / Casual Leave |

**Apply for Leave** button (copper, top right)

**Table Columns:**
| Column | Detail |
|--------|--------|
| Request # | `LV-YYYY-####` |
| Employee | |
| Type | |
| From | Date |
| To | Date |
| Days | Count |
| Submitted | Date |
| Status | Pending Approval (amber) / Approved (green) / Rejected (red) |
| Actions | **Approve** + **Reject** (Pending) · **View** (others) |

#### Tab 2: Leave Balances
Cross-table: Employee rows × (Annual Leave / Sick Leave / Casual Leave) columns  
Each leave type shows: Entitled · Used · Balance  
Balance badge colour: green if >5 days, amber if 2–5, red if <2

#### Apply for Leave Modal
| Field | Required |
|-------|----------|
| Employee | ✓ (select) |
| Leave Type | ✓ (Annual / Sick / Casual) |
| From Date | ✓ |
| To Date | ✓ |
| Reason | — (textarea) |

**Leave types (from system):**
- Annual Leave: 14 days entitlement per year
- Sick Leave: 7 days entitlement per year
- Casual Leave: 7 days entitlement per year

**Business rules:**
- Leave request enters approval engine (type `LEAVE`)
- Approval routes to HR Manager
- Approved leave auto-marks corresponding attendance days as `L`
- Leave balance = Entitled − Used (days approved in current year)
- Rejected leave retains balance

### Screen: Salary Advances
**Route:** `/hr/advances`

#### Summary Stats
Total Outstanding (LKR) · Pending Approval count · This Month Deductions (LKR)

#### Table Columns
| Column | Detail |
|--------|--------|
| Advance # | `ADV-YYYY-####` |
| Employee | |
| Amount | LKR |
| Request Date | |
| Reason | |
| Monthly Deduction | LKR per month |
| Outstanding | Remaining LKR |
| Status | Pending Approval (amber) / Approved (green) / Fully Repaid (gray) / Rejected (gray) |
| Actions | **Approve** + **Reject** (Pending) · **View** (others) |

#### New Advance Request Modal
| Field | Required |
|-------|----------|
| Employee | ✓ (select) |
| Amount (LKR) | ✓ |
| Request Date | ✓ |
| Reason | ✓ (textarea) |
| Proposed Monthly Deduction (LKR) | ✓ |

**Business rules:**
- Advance request enters approval engine (type `SALARY_ADVANCE`)
- On approval: approved amount recorded; outstanding = amount
- Each payroll run: monthly deduction subtracted from net pay; outstanding reduced
- Outstanding = 0 → status becomes Fully Repaid
- Only one active advance per employee at a time

### Screen: Payroll
**Route:** `/hr/payroll`

#### Run Header Card
| Element | Detail |
|---------|--------|
| Period | Month + Year (e.g. "June 2026") |
| Type | Monthly |
| Status | Draft / Approved / Posted / Paid badge |

#### Status Stepper (4 steps)
`1 Draft` → `2 Approved` → `3 Posted` → `4 Paid`  
Active step = copper bg; Done step = green bg with checkmark

#### Topbar Actions (context-sensitive)
| Button | Shown when |
|--------|-----------|
| Calculate Payroll | Draft, pre-calculation |
| Approve Run | Draft, post-calculation |
| Download Bank File | After Approve |

#### Pre-Calculation State
Placeholder card with "Ready to Calculate" + Calculate Payroll button

#### Post-Calculation State

**Summary cards (4):**
Employees count · Total Gross · Total Deductions · Total Net Pay

**Payslips Table:**
| Column | Detail |
|--------|--------|
| Emp # | |
| Name | |
| Type | Permanent / Contract / Casual Daily badge |
| Days Worked | Numeric for Casual Daily; `—` for monthly employees |
| Gross Pay | LKR |
| EPF 8% | LKR deduction (red) |
| Advance | LKR deduction if applicable (amber); `—` if none |
| Net Pay | LKR (bold) |
| Actions | **View** (opens Payslip modal) |

**Footer row:** TOTALS row

#### Payslip View Modal
Employee name + number + type header  
Table:
- Gross Pay (green)
- Days Worked (for casual daily only)
- Deductions section:
  - EPF Employee 8%
  - Salary Advance (if any)
- Net Pay (copper bold)

Print button

#### Approve Run Confirm Dialog
Confirmation text: "All X payslips will be locked. Cannot be undone."  
**Approve Run** button

**Business rules:**
- Calculate Payroll:
  - Permanent/Contract: gross = basic salary
  - Casual Daily: gross = daily_rate × days_present (from attendance for the month)
  - Deductions: EPF 8% employee share; salary advance monthly deduction
  - Net Pay = Gross − EPF − Advance
- Approve Run: locks all payslips; status → Approved
- Post Run: posts journal entry DR 5300 / CR (2200 EPF + 2210 ETF + 1110 Bank); status → Posted
- Mark Paid: status → Paid
- Download Bank File: CSV with employee bank details + net pay amounts
- Employer EPF (12%) and ETF (3%) tracked separately as employer contributions (not deducted from employee)

**Sample payroll data (15 employees, June 2026):**
Total Gross: LKR 1,016,500 · Total Deductions: LKR 101,510 · Total Net Pay: LKR 879,740

### Backend Checklist — HR & Payroll

- [x] `hr.employee` table (full_name, nic, phone, email, emergency_contact, type, designation, site_id, join_date, basic_salary, daily_rate, epf_applicable, bank_name, branch, account_number, status)
- [x] `hr.leave_type` table + `hr.leave_entitlement` + `hr.leave_request` tables
- [x] `hr.attendance` table (employee_id, date, status: PRESENT/ABSENT/HALF_DAY/ON_LEAVE/HOLIDAY/WEEKEND)
- [x] `hr.salary_advance` table (employee_id, amount, monthly_deduction, outstanding, reason, status)
- [x] `hr.payroll_component` table (seeded: Basic Salary, Daily Rate, EPF Employee, ETF Employer, EPF Employer)
- [x] `hr.payroll_run` table (period_year, period_month, status: DRAFT/APPROVED/POSTED/PAID)
- [x] `hr.payslip` + `hr.payslip_line` tables
- [x] `GET/POST /hr/employees`; `GET/PUT /hr/employees/{id}`
- [x] `GET /hr/attendance?year=&month=&site=` — returns grid data
- [x] `POST /hr/attendance/bulk` — save all attendance records for month
- [x] `GET /hr/attendance/export` — CSV download
- [x] `GET/POST /hr/leave/requests`; `POST /hr/leave/requests/{id}/submit`
- [x] `POST /hr/leave/requests/{id}/cancel`
- [x] `GET /hr/leave/balances?employeeId=` (or all employees)
- [x] `GET/POST /hr/advances`
- [x] `POST /hr/advances/{id}/submit` — enters approval engine (type `SALARY_ADVANCE`)
- [x] `GET/POST /hr/payroll/runs`
- [x] `POST /hr/payroll/runs/{id}/calculate` — generates payslips
- [x] `POST /hr/payroll/runs/{id}/approve` — locks payslips, requires `hr:run_payroll` permission
- [x] `POST /hr/payroll/runs/{id}/post` — posts journals via `PayrollRunPostedEvent`
- [x] `POST /hr/payroll/runs/{id}/mark-paid`
- [x] `GET /hr/payroll/runs/{id}/bank-file` — CSV download
- [x] `GET /hr/payroll/runs/{id}/export` — Excel export
- [x] Payroll calculation: permanent/contract = basic_salary; casual_daily = daily_rate × count(PRESENT) from attendance; deductions = EPF 8% + active advance monthly_deduction
- [x] Leave approval listener: on `LEAVE` approval → set attendance rows to `ON_LEAVE` for leave dates
- [x] Advance approval listener: on `SALARY_ADVANCE` approval → set advance status APPROVED
- [x] `PayrollRunPostedEvent` → `PayrollFinanceListener`: DR 5300 / CR (2200 + 2210 + 1110)
- [x] Document sequences: EMPLOYEE, ADV, LV, PAYROLL_RUN via `PlatformApi.nextDocumentNumber()`
- [x] EPF/ETF rates from `PlatformApi.getEpfEmployeeRate()` / `getEpfEmployerRate()` / `getEtfRate()`

### Frontend Checklist — HR & Payroll

- [x] `src/types/hr.ts` — Employee, Attendance, LeaveRequest, LeaveBalance, SalaryAdvance, PayrollRun, Payslip
- [x] `src/api/hr.ts`
- [x] `src/hooks/hr/index.ts`
- [x] `EmployeesPage.tsx` — filters + table + 4-section Add Employee modal (type-conditional salary field)
- [x] `AttendancePage.tsx` — month/site filter + employees×days grid + click-to-cycle status + amber pending-change tracking + Bulk Save + Export
- [x] `LeavePage.tsx` — two tabs: Leave Requests (approve/reject + Apply modal) + Leave Balances (cross-table with colour-coded balance badges)
- [x] `AdvancesPage.tsx` — summary stats + table + Approve/Reject + New Advance modal
- [x] `PayrollPage.tsx` — run header + 4-step stepper + Calculate/Approve/Post/Mark Paid buttons + payslip table + Payslip modal with Print + Download Bank File

---

## Cross-Module Integration Map

| Source Event | Published by | Consumed by | Action |
|-------------|-------------|-------------|--------|
| GRN confirmed | Inventory | Finance | Post DR 1200 / CR 1100 or 2100 |
| Issue Note confirmed | Inventory | Finance | Post DR 5400 / CR 1200 |
| Supplier payment recorded | Finance | Finance | Post DR 2100 / CR 1110 |
| Payroll run posted | HR | Finance | Post DR 5300 / CR 2200 + 2210 + 1110 |
| PR approval decision | Platform | Procurement | Update PR status |
| Petty Cash approval | Platform | Finance | Update voucher status, reduce float balance |
| Stock Adjustment approval | Platform | Inventory | Update stock balance |
| Leave approval | Platform | HR | Mark attendance as ON_LEAVE |
| Salary Advance approval | Platform | HR | Activate advance record |

---

## Routes Reference

| Route | Page |
|-------|------|
| `/login` | LoginPage |
| `/` | DashboardPage (role-based) |
| `/approvals` | ApprovalsPage |
| `/admin/users` | UsersPage |
| `/admin/roles` | RolesPage |
| `/admin/sites` | SitesPage |
| `/admin/settings` | SettingsPage |
| `/procurement/suppliers` | SupplierListPage |
| `/procurement/requisitions` | PRListPage |
| `/procurement/requisitions/new` | PRCreatePage |
| `/procurement/requisitions/:id` | PRDetailPage |
| `/procurement/quotations` | QuotationListPage |
| `/procurement/purchase-orders` | POListPage |
| `/procurement/purchase-orders/:id` | PODetailPage |
| `/inventory/items` | ItemListPage |
| `/inventory/stores` | StoresPage |
| `/inventory/stock` | StockBalancePage |
| `/inventory/stock/ledger` | StockLedgerPage |
| `/inventory/grns` | GrnListPage |
| `/inventory/grns/new` | GrnCreatePage |
| `/inventory/issue-notes` | IssueNoteListPage |
| `/inventory/issue-notes/new` | IssueNoteCreatePage |
| `/inventory/transfers` | StockTransfersPage |
| `/inventory/adjustments` | StockAdjustmentsPage |
| `/finance/accounts` | ChartOfAccountsPage |
| `/finance/journals` | JournalsPage |
| `/finance/petty-cash` | PettyCashPage |
| `/finance/payables` | PayablesPage |
| `/finance/bank` | BankPage |
| `/finance/budgets` | BudgetsPage |
| `/finance/periods` | PeriodsPage |
| `/finance/expense-categories` | ExpenseCategoriesPage |
| `/hr/employees` | EmployeesPage |
| `/hr/attendance` | AttendancePage |
| `/hr/leave` | LeavePage |
| `/hr/advances` | AdvancesPage |
| `/hr/payroll` | PayrollPage |

---

## Development Priority Order

1. **Platform** — DB schema, JWT auth, roles, approval engine, document sequences, settings (Steps 1–8) ✓
2. **Procurement** — Suppliers, Items catalogue, PR, Quotations, POs (Steps 9–14) ✓
3. **Inventory** — Stores, GRN, Stock ledger, Issue Notes, Transfers, Adjustments (Steps 15–16) ✓
4. **Finance** — Chart of Accounts, Journals, event listeners, Petty Cash, Payables, Bank, Budgets (Steps 17–20) ✓
5. **HR** — Employee registry, Leave, Attendance, Advances, Payroll engine (Steps 21–22) ✓
6. **Analytics** — Materialized views, Dashboard APIs, Excel exports (Steps 23–24) ✓
7. **Frontend Shell** — Auth, routing, sidebar, layout (Step 25) ✓
8. **Frontend Procurement pages** (Step 26) ✓
9. **Frontend Inventory pages** (Step 27) ✓
10. **Frontend Finance pages** (Step 28) ✓
11. **Frontend HR pages** (Step 29) ✓
12. **Frontend Dashboards** (Step 30) ✓
13. **CI/CD pipeline** — GitHub Actions (Step 31)
14. **Production hardening** — Logging, monitoring, backups

---

*Guide generated from 34 approved client prototype HTML files. Last updated: June 2026.*
