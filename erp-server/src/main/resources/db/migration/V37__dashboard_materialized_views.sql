-- ═══════════════════════════════════════════════════════════════════════════
-- Step 23 — Materialized views for dashboards
-- Refresh nightly at 1am (DashboardRefreshService) or on-demand via admin API.
-- Each view has a UNIQUE index so REFRESH ... CONCURRENTLY can run without
-- blocking reads.
-- ═══════════════════════════════════════════════════════════════════════════

-- ── 1. Monthly spend by expense account ──────────────────────────────────────
CREATE MATERIALIZED VIEW mv_monthly_spend_by_category AS
SELECT
    je.company_id,
    EXTRACT(YEAR  FROM je.entry_date)::INT AS year,
    EXTRACT(MONTH FROM je.entry_date)::INT AS month,
    coa.id                                 AS account_id,
    coa.name                               AS category_name,
    SUM(jl.debit)                          AS total_debit
FROM  finance.journal_line      jl
JOIN  finance.journal_entry     je  ON jl.entry_id   = je.id
JOIN  finance.chart_of_account  coa ON jl.account_id = coa.id
WHERE je.source_type IN ('GRN','PETTY_CASH','BANK','PAYROLL','ISSUE')
  AND coa.account_type = 'expense'
  AND jl.debit > 0
GROUP BY je.company_id, year, month, coa.id, coa.name
WITH NO DATA;

CREATE UNIQUE INDEX idx_mv_spend_cat
    ON mv_monthly_spend_by_category (company_id, year, month, account_id);

-- ── 2. Spend by project site ─────────────────────────────────────────────────
CREATE MATERIALIZED VIEW mv_spend_by_project_site AS
SELECT
    je.company_id,
    EXTRACT(YEAR  FROM je.entry_date)::INT AS year,
    EXTRACT(MONTH FROM je.entry_date)::INT AS month,
    jl.project_site_id,
    SUM(jl.debit)                          AS total_cost
FROM  finance.journal_line  jl
JOIN  finance.journal_entry je  ON jl.entry_id = je.id
WHERE jl.project_site_id IS NOT NULL
  AND jl.debit > 0
GROUP BY je.company_id, year, month, jl.project_site_id
WITH NO DATA;

CREATE UNIQUE INDEX idx_mv_spend_site
    ON mv_spend_by_project_site (company_id, year, month, project_site_id);

-- ── 3. Supplier ageing snapshot ──────────────────────────────────────────────
CREATE MATERIALIZED VIEW mv_supplier_ageing_snapshot AS
SELECT
    sp.company_id,
    sp.supplier_id,
    SUM(CASE WHEN CURRENT_DATE <= sp.due_date
             THEN sp.outstanding_balance ELSE 0 END)              AS current_balance,
    SUM(CASE WHEN CURRENT_DATE - sp.due_date BETWEEN 1  AND 30
             THEN sp.outstanding_balance ELSE 0 END)              AS overdue_30,
    SUM(CASE WHEN CURRENT_DATE - sp.due_date BETWEEN 31 AND 60
             THEN sp.outstanding_balance ELSE 0 END)              AS overdue_60,
    SUM(CASE WHEN CURRENT_DATE - sp.due_date > 60
             THEN sp.outstanding_balance ELSE 0 END)              AS overdue_90_plus,
    SUM(sp.outstanding_balance)                                   AS total_outstanding
FROM  finance.supplier_payable sp
WHERE sp.status               = 'open'
  AND sp.outstanding_balance  > 0
GROUP BY sp.company_id, sp.supplier_id
WITH NO DATA;

CREATE UNIQUE INDEX idx_mv_ageing
    ON mv_supplier_ageing_snapshot (company_id, supplier_id);

-- ── 4. Stock valuation by store / item ───────────────────────────────────────
CREATE MATERIALIZED VIEW mv_stock_valuation AS
SELECT
    sb.company_id,
    sb.store_id,
    s.name                        AS store_name,
    sb.item_id,
    i.code                        AS item_code,
    i.name                        AS item_name,
    ic.name                       AS category_name,
    sb.qty_on_hand,
    sb.avg_cost,
    sb.qty_on_hand * sb.avg_cost  AS total_value
FROM  inventory.stock_balance  sb
JOIN  inventory.item           i   ON sb.item_id    = i.id
JOIN  inventory.store          s   ON sb.store_id   = s.id
LEFT JOIN inventory.item_category ic ON i.category_id = ic.id
WHERE sb.qty_on_hand > 0
WITH NO DATA;

CREATE UNIQUE INDEX idx_mv_stock
    ON mv_stock_valuation (company_id, store_id, item_id);

-- ── 5. Payroll cost by project site ──────────────────────────────────────────
-- COALESCE maps NULL project_site_id to a sentinel so the UNIQUE index works
-- without NULLS NOT DISTINCT (supported in PG 15+ but sentinel is more portable).
CREATE MATERIALIZED VIEW mv_payroll_cost_by_site AS
SELECT
    pr.company_id,
    pr.period_year                                                               AS year,
    pr.period_month                                                              AS month,
    COALESCE(e.project_site_id,
             '00000000-0000-0000-0000-000000000000'::UUID)                       AS project_site_id,
    SUM(ps.gross_salary)                                                         AS total_gross,
    SUM(ps.net_salary)                                                           AS total_net_pay,
    COUNT(*)::INT                                                                AS headcount
FROM  hr.payslip     ps
JOIN  hr.payroll_run pr ON ps.payroll_run_id = pr.id
JOIN  hr.employee    e  ON ps.employee_id    = e.id
WHERE pr.status IN ('posted', 'paid')
GROUP BY pr.company_id, pr.period_year, pr.period_month,
         COALESCE(e.project_site_id, '00000000-0000-0000-0000-000000000000'::UUID)
WITH NO DATA;

CREATE UNIQUE INDEX idx_mv_payroll_site
    ON mv_payroll_cost_by_site (company_id, year, month, project_site_id);

-- ── platform:admin permission ─────────────────────────────────────────────────
INSERT INTO platform.permission (id, module, action, description)
VALUES (gen_random_uuid(), 'platform', 'admin', 'Platform administration (refresh views, system config)')
ON CONFLICT (module, action) DO NOTHING;

INSERT INTO platform.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM   platform.role r
       CROSS JOIN platform.permission p
WHERE  r.name = 'System Admin'
  AND  p.module = 'platform' AND p.action = 'admin'
ON CONFLICT DO NOTHING;
