CREATE TABLE finance.journal_entry (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   UUID        NOT NULL,
    entry_number VARCHAR(50) NOT NULL,
    entry_date   DATE        NOT NULL,
    source_type  VARCHAR(30) NOT NULL
                     CHECK (source_type IN ('GRN','SUPPLIER_PAYMENT','PAYROLL','PETTY_CASH',
                                            'PETTY_CASH_REPLENISHMENT','BANK','ADJUSTMENT')),
    source_id    UUID        NOT NULL,
    description  TEXT        NOT NULL,
    period_id    UUID        NOT NULL REFERENCES finance.financial_period(id),
    posted_by    UUID        NOT NULL,
    posted_at    TIMESTAMPTZ NOT NULL,
    is_reversed  BOOLEAN     NOT NULL DEFAULT false,
    reversal_of  UUID        REFERENCES finance.journal_entry(id)
);

CREATE INDEX idx_journal_entry_company ON finance.journal_entry(company_id);
CREATE INDEX idx_journal_entry_period  ON finance.journal_entry(period_id);
CREATE INDEX idx_journal_entry_source  ON finance.journal_entry(source_id);

CREATE TABLE finance.journal_line (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    entry_id        UUID          NOT NULL REFERENCES finance.journal_entry(id),
    account_id      UUID          NOT NULL REFERENCES finance.chart_of_account(id),
    debit           NUMERIC(15,2) NOT NULL DEFAULT 0,
    credit          NUMERIC(15,2) NOT NULL DEFAULT 0,
    project_site_id UUID,
    supplier_id     UUID,
    employee_id     UUID,
    description     VARCHAR(500),
    line_number     INTEGER       NOT NULL
);

CREATE INDEX idx_journal_line_entry   ON finance.journal_line(entry_id);
CREATE INDEX idx_journal_line_account ON finance.journal_line(account_id);

-- Document sequence for journal entries
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'JOURNAL_ENTRY', 'JE', 1, true, 2026);
