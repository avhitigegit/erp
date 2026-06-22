CREATE TABLE hr.payroll_component (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID        NOT NULL,
    code            VARCHAR(30) NOT NULL,
    name            VARCHAR(100) NOT NULL,
    component_type  VARCHAR(20) NOT NULL CHECK (component_type IN ('earning','deduction')),
    formula_type    VARCHAR(30) NOT NULL
                        CHECK (formula_type IN ('fixed','percentage_of_basic','attendance_based','manual')),
    is_taxable      BOOLEAN     NOT NULL DEFAULT false,
    is_system       BOOLEAN     NOT NULL DEFAULT false,
    status          VARCHAR(20) NOT NULL DEFAULT 'active',
    UNIQUE (company_id, code)
);

CREATE TABLE hr.payroll_run (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID        NOT NULL,
    run_number          VARCHAR(30) NOT NULL,
    period_year         INTEGER     NOT NULL,
    period_month        INTEGER     NOT NULL,
    run_type            VARCHAR(20) NOT NULL CHECK (run_type IN ('monthly','daily_wage')),
    status              VARCHAR(20) NOT NULL DEFAULT 'draft'
                            CHECK (status IN ('draft','approved','posted','paid')),
    total_gross         NUMERIC(15,2),
    total_net           NUMERIC(15,2),
    total_epf_employee  NUMERIC(15,2),
    total_epf_employer  NUMERIC(15,2),
    total_etf           NUMERIC(15,2),
    total_advance_deduction NUMERIC(15,2) DEFAULT 0,
    journal_entry_id    UUID,
    approved_by         UUID,
    approved_at         TIMESTAMPTZ,
    posted_at           TIMESTAMPTZ,
    created_by          UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payroll_run_company ON hr.payroll_run (company_id);
CREATE INDEX idx_payroll_run_period  ON hr.payroll_run (period_year, period_month);

CREATE TABLE hr.payslip (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    payroll_run_id  UUID        NOT NULL REFERENCES hr.payroll_run (id),
    employee_id     UUID        NOT NULL REFERENCES hr.employee (id),
    emp_number      VARCHAR(30),
    emp_name        VARCHAR(200),
    period_year     INTEGER     NOT NULL,
    period_month    INTEGER     NOT NULL,
    days_worked     NUMERIC(5,1),
    ot_hours        NUMERIC(5,2),
    gross_salary    NUMERIC(15,2) NOT NULL,
    total_deductions NUMERIC(15,2) NOT NULL DEFAULT 0,
    net_salary      NUMERIC(15,2) NOT NULL,
    epf_employee    NUMERIC(15,2) DEFAULT 0,
    epf_employer    NUMERIC(15,2) DEFAULT 0,
    etf             NUMERIC(15,2) DEFAULT 0,
    advance_deduction NUMERIC(15,2) DEFAULT 0,
    bank_name       VARCHAR(100),
    branch          VARCHAR(100),
    account_number  VARCHAR(50),
    UNIQUE (payroll_run_id, employee_id)
);

CREATE TABLE hr.payslip_line (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    payslip_id      UUID        NOT NULL REFERENCES hr.payslip (id),
    component_code  VARCHAR(30) NOT NULL,
    component_name  VARCHAR(100) NOT NULL,
    component_type  VARCHAR(20) NOT NULL,
    amount          NUMERIC(15,2) NOT NULL,
    line_number     INTEGER     NOT NULL
);

-- Document sequence for payroll runs
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(),
        '00000000-0000-0000-0000-000000000001',
        'PAYROLL_RUN', 'PAY-RUN', 1, true, EXTRACT(YEAR FROM NOW())::INTEGER)
ON CONFLICT (company_id, doc_type) DO NOTHING;

-- Seed payroll components
INSERT INTO hr.payroll_component (id, company_id, code, name, component_type, formula_type, is_taxable, is_system, status)
VALUES
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001',
     'BASIC',       'Basic Salary',              'earning',   'fixed',                false, true,  'active'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001',
     'OT_PAY',      'OT Pay',                    'earning',   'attendance_based',     false, false, 'active'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001',
     'EPF_EMP',     'EPF Employee Deduction',    'deduction', 'percentage_of_basic',  false, true,  'active'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001',
     'ADV_DED',     'Advance Deduction',         'deduction', 'manual',               false, true,  'active'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001',
     'NO_PAY',      'No-Pay',                    'deduction', 'attendance_based',     false, false, 'active');

-- Add run_payroll permission
INSERT INTO platform.permission (id, module, action, description)
VALUES (gen_random_uuid(), 'hr', 'run_payroll', 'Create and process payroll runs')
ON CONFLICT (module, action) DO NOTHING;

-- Grant to System Admin
INSERT INTO platform.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM   platform.role r
       CROSS JOIN platform.permission p
WHERE  r.name = 'System Admin'
  AND  p.module = 'hr' AND p.action = 'run_payroll'
ON CONFLICT DO NOTHING;
