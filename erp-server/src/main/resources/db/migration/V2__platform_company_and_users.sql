CREATE TABLE platform.company (
    id              UUID PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    country         VARCHAR(100),
    currency_code   CHAR(3)      NOT NULL DEFAULT 'LKR',
    status          VARCHAR(50)  NOT NULL DEFAULT 'active',
    settings        JSONB,
    created_by      UUID,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by      UUID,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted         BOOLEAN      NOT NULL DEFAULT false
);

CREATE TABLE platform.app_user (
    id              UUID         PRIMARY KEY,
    company_id      UUID         NOT NULL REFERENCES platform.company(id),
    username        VARCHAR(100) NOT NULL,
    email           VARCHAR(255),
    password_hash   VARCHAR(255) NOT NULL,
    status          VARCHAR(50)  NOT NULL DEFAULT 'active',
    employee_id     UUID,
    created_by      UUID,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by      UUID,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted         BOOLEAN      NOT NULL DEFAULT false,
    UNIQUE (company_id, username)
);

CREATE TABLE platform.role (
    id              UUID         PRIMARY KEY,
    company_id      UUID         REFERENCES platform.company(id),
    name            VARCHAR(100) NOT NULL,
    description     VARCHAR(500),
    created_by      UUID,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by      UUID,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted         BOOLEAN      NOT NULL DEFAULT false
);

CREATE TABLE platform.permission (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    module      VARCHAR(100) NOT NULL,
    action      VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    UNIQUE (module, action)
);

CREATE TABLE platform.role_permission (
    role_id       UUID NOT NULL REFERENCES platform.role(id),
    permission_id UUID NOT NULL REFERENCES platform.permission(id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE platform.user_role (
    user_id     UUID        NOT NULL REFERENCES platform.app_user(id),
    role_id     UUID        NOT NULL REFERENCES platform.role(id),
    assigned_by UUID,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, role_id)
);

-- ─── Indexes ───────────────────────────────────────────────────────────────────
CREATE INDEX idx_app_user_company ON platform.app_user(company_id);
CREATE INDEX idx_role_company      ON platform.role(company_id);

-- ─── Seed: company ─────────────────────────────────────────────────────────────
INSERT INTO platform.company (id, name, country, currency_code, status)
VALUES ('00000000-0000-0000-0000-000000000001',
        'Resources and Mining (Pvt) Ltd',
        'LK', 'LKR', 'active');

-- ─── Seed: permissions ─────────────────────────────────────────────────────────
INSERT INTO platform.permission (module, action, description) VALUES
  -- procurement
  ('procurement', 'create_pr',          'Create Purchase Requisition'),
  ('procurement', 'approve_pr',         'Approve Purchase Requisition'),
  ('procurement', 'create_po',          'Create Purchase Order'),
  ('procurement', 'approve_po',         'Approve / Issue Purchase Order'),
  ('procurement', 'manage_suppliers',   'Create and manage suppliers'),
  ('procurement', 'manage_quotations',  'Manage quotations and comparisons'),
  -- inventory
  ('inventory',   'receive_goods',      'Create and confirm GRNs'),
  ('inventory',   'issue_items',        'Create and confirm Issue Notes'),
  ('inventory',   'manage_items',       'Manage item master and categories'),
  ('inventory',   'adjust_stock',       'Submit stock adjustments'),
  -- finance
  ('finance',     'manage_petty_cash',  'Create and manage petty cash vouchers'),
  ('finance',     'approve_petty_cash', 'Approve petty cash vouchers'),
  ('finance',     'manage_payables',    'Record and manage supplier payments'),
  ('finance',     'view_ledger',        'View journal entries and trial balance'),
  ('finance',     'manage_budgets',     'Create and update budgets'),
  -- hr
  ('hr',          'manage_employees',   'Add and manage employee records'),
  ('hr',          'manage_attendance',  'Enter and edit attendance records'),
  ('hr',          'manage_leave',       'Manage leave types and entitlements'),
  ('hr',          'run_payroll',        'Create and process payroll runs'),
  ('hr',          'approve_leave',      'Approve leave requests'),
  ('hr',          'approve_advance',    'Approve salary advance requests'),
  -- platform
  ('platform',    'manage_users',       'Create and manage system users'),
  ('platform',    'manage_roles',       'Create and manage roles and permissions'),
  ('platform',    'manage_settings',    'Manage application settings');

-- ─── Seed: System Admin role ───────────────────────────────────────────────────
INSERT INTO platform.role (id, company_id, name, description)
VALUES ('00000000-0000-0000-0000-000000000010',
        '00000000-0000-0000-0000-000000000001',
        'System Admin',
        'Full access to all modules and settings');

-- Assign every permission to System Admin
INSERT INTO platform.role_permission (role_id, permission_id)
SELECT '00000000-0000-0000-0000-000000000010', id
FROM platform.permission;

-- ─── Seed: admin user (password: Admin@1234) ───────────────────────────────────
INSERT INTO platform.app_user (id, company_id, username, email, password_hash, status)
VALUES ('00000000-0000-0000-0000-000000000100',
        '00000000-0000-0000-0000-000000000001',
        'admin',
        'admin@erp.local',
        '$2b$10$1qYcbvwdXY9LqKYesI1tpeRMvuUgwseG9qmd4EqvghgxRqXyaUOMS',
        'active');

-- Assign System Admin role to admin user
INSERT INTO platform.user_role (user_id, role_id, assigned_at)
VALUES ('00000000-0000-0000-0000-000000000100',
        '00000000-0000-0000-0000-000000000010',
        NOW());
