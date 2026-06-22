CREATE TABLE hr.leave_type (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID        NOT NULL,
    code            VARCHAR(20) NOT NULL,
    name            VARCHAR(100) NOT NULL,
    days_per_year   INTEGER     NOT NULL,
    is_paid         BOOLEAN     NOT NULL DEFAULT true,
    carry_forward   BOOLEAN     NOT NULL DEFAULT false,
    UNIQUE (company_id, code)
);

CREATE TABLE hr.leave_entitlement (
    id              UUID    PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id     UUID    NOT NULL REFERENCES hr.employee (id),
    leave_type_id   UUID    NOT NULL REFERENCES hr.leave_type (id),
    year            INTEGER NOT NULL,
    entitled_days   NUMERIC(5,1) NOT NULL,
    used_days       NUMERIC(5,1) NOT NULL DEFAULT 0,
    UNIQUE (employee_id, leave_type_id, year)
);

CREATE TABLE hr.leave_request (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID        NOT NULL,
    request_number      VARCHAR(30) NOT NULL,
    employee_id         UUID        NOT NULL REFERENCES hr.employee (id),
    leave_type_id       UUID        NOT NULL REFERENCES hr.leave_type (id),
    from_date           DATE        NOT NULL,
    to_date             DATE        NOT NULL,
    days_requested      NUMERIC(5,1) NOT NULL,
    reason              TEXT,
    status              VARCHAR(20) NOT NULL DEFAULT 'pending_approval'
                            CHECK (status IN ('pending_approval','approved','rejected','cancelled')),
    approval_instance_id UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_leave_request_employee ON hr.leave_request (employee_id);
CREATE INDEX idx_leave_request_status   ON hr.leave_request (status);

-- Seed 3 leave types for the default company
INSERT INTO hr.leave_type (id, company_id, code, name, days_per_year, is_paid, carry_forward)
VALUES
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'AL', 'Annual Leave',  14, true,  true),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'SL', 'Sick Leave',     7, true,  false),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'CL', 'Casual Leave',   7, true,  false);

-- leave request sequence: LEAVE-YYYY-NNNN
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(),
        '00000000-0000-0000-0000-000000000001',
        'LEAVE_REQUEST', 'LEAVE', 1, true, EXTRACT(YEAR FROM NOW())::INTEGER)
ON CONFLICT (company_id, doc_type) DO NOTHING;
