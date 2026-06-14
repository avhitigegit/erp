CREATE TABLE finance.chart_of_account (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   UUID         NOT NULL,
    code         VARCHAR(20)  NOT NULL,
    name         VARCHAR(255) NOT NULL,
    account_type VARCHAR(20)  NOT NULL
                     CHECK (account_type IN ('asset','liability','equity','income','expense')),
    parent_id    UUID         REFERENCES finance.chart_of_account(id),
    is_system    BOOLEAN      NOT NULL DEFAULT false,
    is_active    BOOLEAN      NOT NULL DEFAULT true,
    UNIQUE(company_id, code)
);

CREATE INDEX idx_coa_company ON finance.chart_of_account(company_id);
CREATE INDEX idx_coa_type    ON finance.chart_of_account(account_type);

CREATE TABLE finance.financial_period (
    id         UUID    PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID    NOT NULL,
    year       INTEGER NOT NULL,
    month      INTEGER NOT NULL,
    status     VARCHAR(10) NOT NULL DEFAULT 'open'
                   CHECK (status IN ('open','locked')),
    locked_by  UUID,
    locked_at  TIMESTAMPTZ,
    UNIQUE(company_id, year, month)
);

CREATE INDEX idx_financial_period_company ON finance.financial_period(company_id);

CREATE TABLE finance.expense_category (
    id                 UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id         UUID         NOT NULL,
    name               VARCHAR(255) NOT NULL,
    default_account_id UUID         REFERENCES finance.chart_of_account(id),
    status             VARCHAR(20)  NOT NULL DEFAULT 'active',
    UNIQUE(company_id, name)
);

CREATE INDEX idx_expense_category_company ON finance.expense_category(company_id);

-- ── Seed: system chart of accounts ────────────────────────────────────────────
INSERT INTO finance.chart_of_account (id, company_id, code, name, account_type, is_system) VALUES
  -- Assets
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '1100', 'Cash in Hand',                 'asset',     true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '1110', 'Bank Account',                 'asset',     true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '1200', 'Inventory Stock',              'asset',     true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '1300', 'Prepaid Expenses',             'asset',     true),
  -- Liabilities
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '2100', 'Accounts Payable (Suppliers)', 'liability', true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '2200', 'EPF Payable',                  'liability', true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '2210', 'ETF Payable',                  'liability', true),
  -- Equity
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '3100', 'Retained Earnings',            'equity',    true),
  -- Expenses
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '5100', 'Procurement Expense',          'expense',   true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '5200', 'Petty Cash Expense',           'expense',   true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '5300', 'Payroll Expense',              'expense',   true),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', '5400', 'Site Operations Expense',      'expense',   true);

-- ── Seed: expense categories ──────────────────────────────────────────────────
INSERT INTO finance.expense_category (id, company_id, name) VALUES
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Field Operations'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Vehicle & Fuel'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Office & Admin'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Labour'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Equipment'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Other');
