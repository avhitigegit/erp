# R&M ERP — Customer Demo Script

**Scenario:** Site Alpha needs a Water Motor. We follow the full lifecycle — from adding the item, raising a requisition, getting quotes, creating a PO, receiving the goods, and then handling HR (leave + payroll) — all as the System Admin.

**Start file:** `prototype/login.html`

---

## PART 1 — LOGIN & OVERVIEW

### Step 1 — Login
- Open `login.html`
- Enter any username/password and click **Sign In**
- *Point out:* Role-based access — employees see only their permitted modules

### Step 2 — Management Dashboard
- You land on `dashboard.html`
- Show the **4 KPI cards** (open PRs, committed spend, stock value, active employees)
- Show the **spend trend chart** and **approval pending alerts**
- *Point out:* Real-time snapshot across all modules in one view

---

## PART 2 — ONE-TIME SETUP (Admin)

### Step 3 — Create a Project Site
- Sidebar → **Administration → Project Sites** (`admin/sites.html`)
- Click **+ New Site** → fill in: Name `Site Alpha`, Type `Mining Site` → Save
- *Point out:* All requisitions and cost tracking are tied to sites

### Step 4 — Add the Item (Water Motor)
- Sidebar → **Inventory → Items & Categories** (`inventory/items.html`)
- Click **+ Add Item** → fill in:
  - Name: `Water Motor 5HP`
  - Category: `Machinery & Equipment`
  - Unit of Measure: `Unit`
  - Reorder Level: `2`
- Click **Save**
- *Point out:* The item catalog is the single source for both procurement and inventory

### Step 5 — Register a Supplier
- Sidebar → **Procurement → Suppliers** (`procurement/suppliers.html`)
- Click **+ Add Supplier** → fill in: Name `Lanka Pumps Ltd`, Payment Terms `Credit 30 days` → Save
- *Point out:* Supplier balance and credit limit tracked automatically

---

## PART 3 — PROCUREMENT CYCLE

### Step 6 — Raise a Purchase Requisition
- Sidebar → **Purchase Requisitions** → click **+ New Requisition** (`procurement/requisition-new.html`)
- Fill in:
  - Project Site: `Site Alpha`
  - Needed By: *(pick a date)*
  - Purpose: `Pump replacement — water motor failed`
- In line items: select `Water Motor 5HP`, Qty `1`, Est. Price `45,000`
- Click **Save as Draft** → then **Submit for Approval**
- *Point out:* PR is now in the approval queue — nothing moves until approved

### Step 7 — Approve the Requisition
- Sidebar → **Pending Approvals** (`approvals.html`)
- Find the PR from Step 6, click **Review** → click **Approve**
- *Point out:* Multi-level approval rules are configured per document type; full audit trail is recorded

### Step 8 — Add Supplier Quotations & Compare
- Sidebar → **Purchase Requisitions** → open the approved PR (`procurement/requisition-detail.html`)
- Click **Add Quotation** → select `Lanka Pumps Ltd`, enter unit price `43,500` → Save
- Add a second quotation for another supplier at `46,200`
- Scroll to **Quotation Comparison** table — lowest price is highlighted in green
- Click **Select** next to Lanka Pumps Ltd → enter justification → Confirm
- *Point out:* System flags the lowest bid automatically; selection is audited with justification

### Step 9 — Generate the Purchase Order
- On the same PR detail page, click **Generate Purchase Order**
- Set Expected Delivery date → click **Create PO**
- You are taken to the PO page (`procurement/purchase-orders.html`)
- Click **Issue PO** to send to supplier
- *Point out:* PO number is auto-generated; committed spend updates the dashboard instantly

### Step 10 — Receive the Goods (GRN)
- Sidebar → **Inventory → Goods Receipt (GRN)** (`inventory/grn-new.html`)
- Select the PO → quantities are pre-filled from the PO lines
- Confirm received quantity `1` → click **Confirm GRN**
- *Point out:* Stock balance updates immediately; payable to Lanka Pumps is auto-created in Finance

### Step 11 — Check Stock Balance
- Sidebar → **Inventory → Stock Balance** (`inventory/stock-balance.html`)
- Filter by item `Water Motor 5HP` — shows `1 Unit` in store
- *Point out:* Any department can check real-time stock without calling the stores team

---

## PART 4 — FINANCE TOUCHPOINTS

### Step 12 — View Supplier Payable
- Sidebar → **Finance → Payables** (`finance/payables.html`)
- Lanka Pumps Ltd payable of `43,500` appears — due date calculated from 30-day credit terms
- *Point out:* Finance never needs to re-enter the invoice — it flows from the GRN automatically

### Step 13 — Petty Cash Voucher (small site expense)
- Sidebar → **Finance → Petty Cash** (`finance/petty-cash.html`)
- Click **+ New Voucher** → Amount `1,500`, Expense `Transport — Water Motor delivery` → Save
- *Point out:* Petty cash is float-based; each voucher reduces the float and posts to the ledger

### Step 14 — Cash & Bank Overview
- Sidebar → **Finance → Cash & Bank Book** (`finance/bank.html`)
- Show current bank balance and recent transactions
- *Point out:* Bank reconciliation is done directly in the system

---

## PART 5 — HR CYCLE

### Step 15 — View Employee Registry
- Sidebar → **HR & Payroll → Employees** (`hr/employees.html`)
- Show the employee list; click **+ Add Employee** if demonstrating onboarding
- *Point out:* Employees linked to project sites for payroll cost allocation

### Step 16 — Approve a Leave Request
- Sidebar → **HR & Payroll → Leave** (`hr/leave.html`)
- A pending leave request is listed — click **Approve**
- *Point out:* Leave balance deducted automatically; linked to attendance for payroll deduction

### Step 17 — Record Attendance
- Sidebar → **HR & Payroll → Attendance** (`hr/attendance.html`)
- Show the monthly attendance grid — daily/half-day/absent marking
- *Point out:* Daily-wage workers are paid based on attendance; salaried workers have deductions for unapproved absences

### Step 18 — Run Monthly Payroll
- Sidebar → **HR & Payroll → Payroll** (`hr/payroll.html`)
- Click **+ New Payroll Run** → select Month & Year → click **Calculate**
- System shows each employee: Basic, Overtime, EPF/ETF deductions, Net Pay
- Click **Post Payroll** → payroll journals are auto-posted to Finance
- *Point out:* EPF/ETF calculated per statutory rates; cost automatically split by project site

---

## PART 6 — WRAP-UP

### Step 19 — Back to Dashboard
- Return to `dashboard.html`
- All numbers have updated:
  - Open PRs decreased
  - Committed spend cleared (PO received)
  - Payables balance shows Lanka Pumps outstanding
  - Payroll cost reflects in HR KPIs
- *Point out:* Every action flows through — no double entry, no spreadsheets

---

## Quick Reference — Page Locations

| Module | Page |
|---|---|
| Login | `login.html` |
| Dashboard | `dashboard.html` |
| Pending Approvals | `approvals.html` |
| Suppliers | `procurement/suppliers.html` |
| New Requisition | `procurement/requisition-new.html` |
| PR Detail / Quotations | `procurement/requisition-detail.html` |
| Purchase Orders | `procurement/purchase-orders.html` |
| Items Catalog | `inventory/items.html` |
| GRN | `inventory/grn-new.html` |
| Stock Balance | `inventory/stock-balance.html` |
| Payables | `finance/payables.html` |
| Petty Cash | `finance/petty-cash.html` |
| Bank Book | `finance/bank.html` |
| Employees | `hr/employees.html` |
| Leave | `hr/leave.html` |
| Attendance | `hr/attendance.html` |
| Payroll | `hr/payroll.html` |
| Project Sites | `admin/sites.html` |
