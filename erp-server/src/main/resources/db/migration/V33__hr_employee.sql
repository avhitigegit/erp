CREATE TABLE hr.employee (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id              UUID        NOT NULL,
    emp_number              VARCHAR(30) NOT NULL,
    first_name              VARCHAR(100) NOT NULL,
    last_name               VARCHAR(100) NOT NULL,
    nic_number              VARCHAR(20),
    type                    VARCHAR(20) NOT NULL CHECK (type IN ('permanent','contract','casual_daily')),
    designation             VARCHAR(100),
    department              VARCHAR(100),
    project_site_id         UUID,
    join_date               DATE        NOT NULL,
    end_date                DATE,
    bank_name               VARCHAR(100),
    branch                  VARCHAR(100),
    account_number          VARCHAR(50),
    basic_salary            NUMERIC(15,2),
    daily_rate              NUMERIC(15,2),
    epf_number              VARCHAR(30),
    phone                   VARCHAR(20),
    email                   VARCHAR(150),
    emergency_contact_name  VARCHAR(100),
    emergency_contact_phone VARCHAR(20),
    status                  VARCHAR(20) NOT NULL DEFAULT 'active'
                                CHECK (status IN ('active','inactive','terminated')),
    created_by              UUID,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by              UUID,
    updated_at              TIMESTAMPTZ,
    deleted                 BOOLEAN     NOT NULL DEFAULT false,
    UNIQUE (company_id, emp_number)
);

CREATE INDEX idx_employee_company  ON hr.employee (company_id);
CREATE INDEX idx_employee_status   ON hr.employee (status);
CREATE INDEX idx_employee_site     ON hr.employee (project_site_id);
CREATE INDEX idx_employee_type     ON hr.employee (type);

-- emp_number sequence bootstrap: EMP-YYYY-NNNN
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(),
        '00000000-0000-0000-0000-000000000001',
        'EMPLOYEE', 'EMP', 1, true, EXTRACT(YEAR FROM NOW())::INTEGER)
ON CONFLICT (company_id, doc_type) DO NOTHING;
