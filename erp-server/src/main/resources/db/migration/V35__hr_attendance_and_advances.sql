CREATE TABLE hr.attendance (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID        NOT NULL,
    employee_id     UUID        NOT NULL REFERENCES hr.employee (id),
    attendance_date DATE        NOT NULL,
    status          VARCHAR(20) NOT NULL
                        CHECK (status IN ('present','absent','half_day','on_leave','holiday')),
    in_time         TIME,
    out_time        TIME,
    overtime_hours  NUMERIC(4,2) NOT NULL DEFAULT 0,
    entered_by      UUID,
    source          VARCHAR(20) NOT NULL DEFAULT 'manual',
    notes           VARCHAR(200),
    UNIQUE (employee_id, attendance_date)
);

CREATE INDEX idx_attendance_company  ON hr.attendance (company_id);
CREATE INDEX idx_attendance_employee ON hr.attendance (employee_id);
CREATE INDEX idx_attendance_date     ON hr.attendance (attendance_date);

CREATE TABLE hr.salary_advance (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID        NOT NULL,
    employee_id         UUID        NOT NULL REFERENCES hr.employee (id),
    amount              NUMERIC(15,2) NOT NULL,
    request_date        DATE        NOT NULL,
    reason              TEXT,
    status              VARCHAR(20) NOT NULL DEFAULT 'pending_approval'
                            CHECK (status IN ('pending_approval','approved','rejected','cancelled')),
    approval_instance_id UUID,
    outstanding_balance NUMERIC(15,2) NOT NULL DEFAULT 0,
    monthly_deduction   NUMERIC(15,2),
    approved_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_salary_advance_employee ON hr.salary_advance (employee_id);
CREATE INDEX idx_salary_advance_status   ON hr.salary_advance (status);

-- hr permissions (already inserted in platform V2 but may be missing — use ON CONFLICT DO NOTHING)
INSERT INTO platform.permission (id, module, action, description)
VALUES
    (gen_random_uuid(), 'hr', 'manage_employees', 'Create and manage employee records'),
    (gen_random_uuid(), 'hr', 'manage_attendance', 'Record and manage attendance'),
    (gen_random_uuid(), 'hr', 'manage_leave',      'Manage leave types, entitlements, requests'),
    (gen_random_uuid(), 'hr', 'approve_leave',     'Approve or reject leave requests'),
    (gen_random_uuid(), 'hr', 'approve_advance',   'Approve or reject salary advance requests')
ON CONFLICT (module, action) DO NOTHING;

-- Assign all hr permissions to System Admin role
INSERT INTO platform.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM   platform.role r
       CROSS JOIN platform.permission p
WHERE  r.name = 'System Admin'
  AND  p.module = 'hr'
ON CONFLICT DO NOTHING;

-- document sequence for salary advance
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(),
        '00000000-0000-0000-0000-000000000001',
        'SALARY_ADVANCE', 'ADV', 1, true, EXTRACT(YEAR FROM NOW())::INTEGER)
ON CONFLICT (company_id, doc_type) DO NOTHING;
