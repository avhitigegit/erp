CREATE TABLE finance.petty_cash_float (
    id                UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id        UUID          NOT NULL,
    custodian_user_id UUID          NOT NULL,
    custodian_name    VARCHAR(200)  NOT NULL,
    float_limit       NUMERIC(15,2) NOT NULL,
    current_balance   NUMERIC(15,2) NOT NULL DEFAULT 0,
    status            VARCHAR(20)   NOT NULL DEFAULT 'active'
                          CHECK (status IN ('active','closed')),
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_pcf_company ON finance.petty_cash_float(company_id);

CREATE TABLE finance.petty_cash_voucher (
    id                    UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id            UUID          NOT NULL,
    voucher_number        VARCHAR(50)   NOT NULL,
    float_id              UUID          NOT NULL REFERENCES finance.petty_cash_float(id),
    voucher_date          DATE          NOT NULL,
    payee                 VARCHAR(200)  NOT NULL,
    category_id           UUID          REFERENCES finance.expense_category(id),
    project_site_id       UUID,
    amount                NUMERIC(15,2) NOT NULL,
    description           TEXT          NOT NULL,
    receipt_attachment_id UUID,
    status                VARCHAR(30)   NOT NULL DEFAULT 'pending_approval'
                              CHECK (status IN ('pending_approval','approved','rejected','voided')),
    approval_instance_id  UUID,
    journal_entry_id      UUID,
    created_by            UUID,
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_pcv_float   ON finance.petty_cash_voucher(float_id);
CREATE INDEX idx_pcv_company ON finance.petty_cash_voucher(company_id);

CREATE TABLE finance.petty_cash_replenishment (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID          NOT NULL,
    float_id        UUID          NOT NULL REFERENCES finance.petty_cash_float(id),
    amount          NUMERIC(15,2) NOT NULL,
    requested_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    paid_from       VARCHAR(20)   CHECK (paid_from IN ('cash','bank')),
    bank_account_id UUID,
    status          VARCHAR(20)   NOT NULL DEFAULT 'pending'
                        CHECK (status IN ('pending','completed')),
    completed_at    TIMESTAMPTZ,
    completed_by    UUID
);

CREATE INDEX idx_pcr_float   ON finance.petty_cash_replenishment(float_id);
CREATE INDEX idx_pcr_company ON finance.petty_cash_replenishment(company_id);
