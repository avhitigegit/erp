# ERP — Remaining Development Checklist

Everything described in the approved prototype that has **not yet been built**.
Mark each item `[x]` when completed.

---

## Summary

| Area | Status |
|------|--------|
| Backend (Java / Spring Boot) | ✅ Complete — all controllers, services, migrations exist |
| Frontend — Procurement pages | ✅ Complete |
| Frontend — Inventory pages (GRN, Issue Notes, Stock, Items, Stores) | ✅ Complete |
| Frontend — Finance (Petty Cash, Payables, Bank, Budgets) | ✅ Complete |
| Frontend — HR (Employees, Attendance, Leave, Payroll) | ✅ Complete |
| Frontend — Dashboards | ✅ Complete |
| Frontend — Admin pages | ⚠ Placeholders only |
| Frontend — Missing pages (9 routes) | ❌ Not built |
| Frontend — Branding / sidebar nav | ⚠ Incomplete |

---

## Step 1 — Admin: Users Page

### Frontend
- [ ] Replace `UsersPage.tsx` placeholder with full implementation
- [ ] Table: Username · Full Name · Email · Roles (badges) · Status (Active/Inactive) · Edit button
- [ ] Add User modal: Username, Full Name, Email, Password, Roles (multi-checkbox)
- [ ] Edit Roles modal: multi-checkbox list of all system roles
- [ ] Deactivate/reactivate user action (toggle status)
- [ ] API calls: `GET /admin/users`, `POST /admin/users`, `PUT /admin/users/{id}`

---

## Step 2 — Admin: Roles & Permissions Page

### Frontend
- [ ] Replace `RolesPage.tsx` placeholder with full implementation
- [ ] Two-pane layout: left = roles list, right = permissions panel for selected role
- [ ] Left pane: role name · description · Edit button per row · Add Role button
- [ ] Right pane: permission checkboxes grouped by module (Platform / Procurement / Inventory / Finance / HR)
- [ ] Add Role modal: Role Name (required), Description (optional)
- [ ] Save permissions button — calls `PUT /admin/roles/{id}`
- [ ] API calls: `GET /admin/roles`, `POST /admin/roles`, `PUT /admin/roles/{id}`, `DELETE /admin/roles/{id}`

---

## Step 3 — Admin: Project Sites Page

### Frontend
- [ ] Create `src/pages/admin/SitesPage.tsx` (file does not exist)
- [ ] Card grid layout — one card per site: Code · Name · Type badge · Location · Status · Active stores count
- [ ] Add Site modal: Site Code, Site Name, Type (Exploration/Project/Office/Vehicle Fleet), Location, Status
- [ ] Edit Site modal: same fields + toggle Active/Inactive
- [ ] Add route `/admin/sites` in `App.tsx`
- [ ] Add "Sites" nav link under Administration in `AppLayout.tsx`
- [ ] API calls: `GET /admin/sites`, `POST /admin/sites`, `PUT /admin/sites/{id}`

---

## Step 4 — Admin: System Settings Page

### Frontend
- [ ] Replace `SettingsPage.tsx` placeholder with full implementation
- [ ] Section 1 — Payroll & Statutory: EPF Employee Rate, EPF Employer Rate, ETF Rate (editable number fields)
- [ ] Section 2 — Procurement Thresholds: Direct Purchase Limit (LKR), Petty Cash Float Maximum (LKR)
- [ ] Section 3 — Finance: Financial Year Start Month, Default Currency
- [ ] Section 4 — Document Sequences: read-only table showing Sequence Name · Current Value · Prefix
- [ ] Section 5 — Notifications: toggle switches per event type
- [ ] Save button per section (or global Save)
- [ ] API calls: `GET /admin/settings`, `PUT /admin/settings`

---

## Step 5 — Approvals Page

### Frontend
- [ ] Create `src/pages/ApprovalsPage.tsx` (file does not exist)
- [ ] Summary chips at top: count of pending items per document type (PR / Petty Cash / Stock Adjustment)
- [ ] Pending Approvals table: Document # · Type badge · Description · Requested By · Date · Amount · Approve + Reject buttons
- [ ] Approval History table: Document # · Type · Decision badge · Decided By · Date · Reason
- [ ] Reject modal: required reason textarea + Confirm Reject button
- [ ] Approve/Reject calls: `POST /approvals/{id}/approve`, `POST /approvals/{id}/reject`
- [ ] Add route `/approvals` in `App.tsx`
- [ ] Add "Approvals" nav link in `AppLayout.tsx` (visible to all authenticated users)

---

## Step 6 — Inventory: Stock Transfers Page

### Frontend
- [ ] Create `src/pages/inventory/StockTransfersPage.tsx` (file does not exist)
- [ ] Summary stats: Total · This Month · In Transit count
- [ ] Transfer History table: Transfer # · Date · From Store · To Store · Items count · Status (Completed/Voided) · View button
- [ ] New Transfer modal: From Store, To Store (must differ), Transfer Date, line items (Item + Qty to Transfer + Unit Cost readonly)
- [ ] View Transfer modal: Date · Status · From/To Store · Items table · Total Value
- [ ] Add route `/inventory/transfers` in `App.tsx`
- [ ] Add "Transfers" nav link under Inventory in `AppLayout.tsx`
- [ ] API calls: `GET /inventory/transfers`, `POST /inventory/transfers`, `POST /inventory/transfers/{id}/void`

---

## Step 7 — Inventory: Stock Adjustments Page

### Frontend
- [ ] Create `src/pages/inventory/StockAdjustmentsPage.tsx` (file does not exist)
- [ ] Warning banner: "Stock adjustments require Finance Manager approval before stock levels are updated"
- [ ] Summary stats: Total · Pending Approval · Approved · Total Impact (LKR)
- [ ] Adjustments table: ADJ # · Date · Store · Reason Code badge · Items count · Total Impact (red if negative) · Status · View button
- [ ] New Adjustment modal: Store, Date, Reason Code (Damage/Loss/Count Correction/Expiry/Other), Reason Detail (required textarea), line items (Item + Current Qty readonly + Qty Change +/- + Unit Cost)
- [ ] View Adjustment modal: all fields read-only + Impact column with ± colour coding
- [ ] Add route `/inventory/adjustments` in `App.tsx`
- [ ] Add "Adjustments" nav link under Inventory in `AppLayout.tsx`
- [ ] API calls: `GET /inventory/adjustments`, `POST /inventory/adjustments`, `POST /inventory/adjustments/{id}/submit`

---

## Step 8 — Finance: Chart of Accounts Page

### Frontend
- [ ] Create `src/pages/finance/ChartOfAccountsPage.tsx` (file does not exist)
- [ ] Info banner: "System accounts (✓) cannot be deleted"
- [ ] Table: Code · Account Name · Type (colour badge: Asset=blue, Liability=red, Equity=purple, Expense=amber, Income=green) · System (✓/—) · Active badge · Edit button (non-system only)
- [ ] Add Account modal: Account Code, Account Type, Account Name, Parent Account (optional select)
- [ ] Edit Account modal: Code (readonly), Type, Name, Status (Active/Inactive) + Delete button (non-system only)
- [ ] Add route `/finance/accounts` in `App.tsx`
- [ ] Add "Chart of Accounts" nav link under Finance in `AppLayout.tsx`
- [ ] API calls: `GET /finance/accounts`, `POST /finance/accounts`, `PUT /finance/accounts/{id}`, `DELETE /finance/accounts/{id}`

---

## Step 9 — Finance: Journals & Trial Balance Page

### Frontend
- [ ] Create `src/pages/finance/JournalsPage.tsx` (file does not exist)
- [ ] Summary stats: Entries This Month · Total Debits · Total Credits · Balance Check ("Balanced")
- [ ] Tab 1 — Journal Entries: Period filter (month picker) + Source Type filter (All/GRN/Issue Note/Supplier Payment/Payroll/Petty Cash/Bank/Adjustment)
- [ ] Journal Entries table: Entry # · Date · Source Type badge · Description · Debit (LKR) · Credit (LKR) · Detail button
- [ ] Note banner: "Auto-posted entries are read-only. Manual adjustments require an Adjustment journal."
- [ ] Export CSV button
- [ ] Journal Detail modal: Entry # · Date · Source · Description · DR/CR lines table · "Entry is balanced" banner
- [ ] Tab 2 — Trial Balance: Period selector + Generate button + Export Excel button
- [ ] Trial Balance table: Code · Account Name · Type · Total Debit · Total Credit · Net Balance · Totals footer
- [ ] Add route `/finance/journals` in `App.tsx`
- [ ] Add "Journals" nav link under Finance in `AppLayout.tsx`
- [ ] API calls: `GET /finance/journals`, `GET /finance/journals/{id}`, `GET /finance/trial-balance?period=YYYY-MM`

---

## Step 10 — Finance: Financial Periods Page

### Frontend
- [ ] Create `src/pages/finance/PeriodsPage.tsx` (file does not exist)
- [ ] Info banner: "Locking a period prevents any new journal entries from being posted for that month."
- [ ] Summary cards: Open Periods · Locked Periods · Total Periods
- [ ] Year selector dropdown
- [ ] Table: Year · Month · Period name · Status (Open/Locked badge) · Locked By · Locked At · Lock Period button (amber, only for Open periods)
- [ ] Lock Period confirmation dialog: "Once locked, no new entries can be posted for this period."
- [ ] Add route `/finance/periods` in `App.tsx`
- [ ] Add "Periods" nav link under Finance in `AppLayout.tsx`
- [ ] API calls: `GET /finance/periods`, `POST /finance/periods/{id}/lock`

---

## Step 11 — Finance: Expense Categories Page

### Frontend
- [ ] Create `src/pages/finance/ExpenseCategoriesPage.tsx` (file does not exist)
- [ ] Summary stats: Total Categories · Active · Accounts Mapped count
- [ ] Table: Category Name · Default Account · Mapped Code (monospace badge) · Status · Edit button
- [ ] Search filter
- [ ] Add Category modal: Category Name (required), Default Account (select from GL expense accounts 5100–5600), Description
- [ ] Edit Category modal: same fields + Status (Active/Inactive)
- [ ] Add route `/finance/expense-categories` in `App.tsx`
- [ ] Add "Expense Categories" nav link under Finance in `AppLayout.tsx`
- [ ] API calls: `GET /finance/expense-categories`, `POST /finance/expense-categories`, `PUT /finance/expense-categories/{id}`

---

## Step 12 — HR: Salary Advances Page

### Frontend
- [ ] Create `src/pages/hr/AdvancesPage.tsx` (file does not exist)
- [ ] Summary stats: Total Outstanding (LKR) · Pending Approval count · This Month Deductions (LKR)
- [ ] Table: Advance # · Employee · Amount · Request Date · Reason · Monthly Deduction · Outstanding · Status badge · Approve + Reject (Pending) / View (others)
- [ ] New Advance Request modal: Employee (select), Amount (LKR), Request Date, Reason (required textarea), Proposed Monthly Deduction (LKR)
- [ ] Approve/Reject via approval engine: `POST /approvals/{instanceId}/approve` and `POST /approvals/{instanceId}/reject`
- [ ] Add route `/hr/advances` in `App.tsx`
- [ ] Add "Advances" nav link under Human Resources in `AppLayout.tsx`
- [ ] API calls: `GET /hr/advances`, `POST /hr/advances`, `POST /hr/advances/{id}/submit`
- [ ] Add `SalaryAdvance` type to `src/types/hr.ts` and hooks to `src/hooks/hr/index.ts`

---

## Step 13 — Sidebar & Routing Cleanup

### Frontend
- [ ] Add all missing routes to `App.tsx`: `/approvals`, `/admin/sites`, `/inventory/transfers`, `/inventory/adjustments`, `/finance/accounts`, `/finance/journals`, `/finance/periods`, `/finance/expense-categories`, `/hr/advances`
- [ ] Add all missing nav links to `AppLayout.tsx` sidebar
- [ ] Add "Approvals" link to sidebar (top-level, visible to all roles)
- [ ] Add "Sites" under Administration group
- [ ] Add "Transfers" and "Adjustments" under Inventory group
- [ ] Add "Chart of Accounts", "Journals", "Periods", "Expense Categories" under Finance group
- [ ] Add "Advances" under Human Resources group
- [ ] Remove `/finance/payments` route and `PaymentsPage` — payments are handled inside PayablesPage modal
- [ ] Remove "Payments" nav link from Finance sidebar group

---

## Step 14 — Branding

### Frontend
- [ ] Change brand colour from blue (`#2563eb`) to copper (`#B8732F`) throughout
- [ ] Update sidebar logo icon background from `bg-blue-600` to `bg-[#B8732F]` in `AppLayout.tsx`
- [ ] Update active nav link highlight from `bg-blue-50 text-blue-700` to copper-tinted equivalent
- [ ] Update Sign In button in `LoginPage.tsx` to copper colour
- [ ] Update all primary action buttons (Submit, Approve, Calculate etc.) that currently use `bg-blue-600` to `bg-[#B8732F]`
- [ ] Update StatCard accent default colour and active/selected states in dashboard components

---

## Cross-Module / Integration Notes

These are confirmed working in the backend. Verify end-to-end in the UI once missing pages are built:
- [ ] Approve a PR → PR status transitions to Approved (visible in PRDetailPage timeline)
- [ ] Confirm a GRN → stock balance increases + journal entry posted (DR 1200 / CR 2100 or 1100)
- [ ] Confirm an Issue Note → stock decreases + journal entry posted (DR 5400 / CR 1200)
- [ ] Approve a Stock Adjustment → stock balance updated
- [ ] Approve a Leave Request → attendance rows auto-set to ON_LEAVE
- [ ] Approve a Salary Advance → advance status becomes Approved; deducted in next payroll run
- [ ] Post a Payroll Run → journal entry posted (DR 5300 / CR 2200 + 2210 + 1110)

---

*Total remaining items: 62*  
*Last updated: June 2026*
