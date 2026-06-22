-- Supplier payables (outstanding amounts owed to suppliers)
CREATE TABLE finance.supplier_payable (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID          NOT NULL,
    supplier_id         UUID          NOT NULL,
    source_type         VARCHAR(20)   NOT NULL CHECK (source_type IN ('PO','GRN')),
    source_id           UUID          NOT NULL,
    source_number       VARCHAR(50),
    original_amount     NUMERIC(15,2) NOT NULL,
    outstanding_balance NUMERIC(15,2) NOT NULL,
    due_date            DATE          NOT NULL,
    status              VARCHAR(20)   NOT NULL DEFAULT 'open'
                            CHECK (status IN ('open','partial','paid','voided')),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_sp_company  ON finance.supplier_payable(company_id);
CREATE INDEX idx_sp_supplier ON finance.supplier_payable(supplier_id);
CREATE INDEX idx_sp_status   ON finance.supplier_payable(status);

-- Supplier payments made
CREATE TABLE finance.supplier_payment (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID          NOT NULL,
    payment_number  VARCHAR(50)   NOT NULL,
    supplier_id     UUID          NOT NULL,
    payment_date    DATE          NOT NULL,
    payment_method  VARCHAR(30)   NOT NULL
                        CHECK (payment_method IN ('cash','bank_transfer','cheque')),
    bank_account_id UUID,
    total_amount    NUMERIC(15,2) NOT NULL,
    reference       VARCHAR(100),
    notes           TEXT,
    journal_entry_id UUID,
    created_by      UUID,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_spay_company  ON finance.supplier_payment(company_id);
CREATE INDEX idx_spay_supplier ON finance.supplier_payment(supplier_id);

-- Allocation of a payment to specific payables
CREATE TABLE finance.payment_allocation (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id       UUID          NOT NULL REFERENCES finance.supplier_payment(id),
    payable_id       UUID          NOT NULL REFERENCES finance.supplier_payable(id),
    allocated_amount NUMERIC(15,2) NOT NULL
);

CREATE INDEX idx_pa_payment ON finance.payment_allocation(payment_id);
CREATE INDEX idx_pa_payable ON finance.payment_allocation(payable_id);

-- Bank accounts
CREATE TABLE finance.bank_account (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID          NOT NULL,
    account_name    VARCHAR(200)  NOT NULL,
    account_number  VARCHAR(100),
    bank_name       VARCHAR(200),
    current_balance NUMERIC(15,2) NOT NULL DEFAULT 0,
    is_active       BOOLEAN       NOT NULL DEFAULT true
);

CREATE INDEX idx_ba_company ON finance.bank_account(company_id);

-- Bank transactions (cash/bank book)
CREATE TABLE finance.bank_transaction (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID          NOT NULL,
    bank_account_id     UUID          NOT NULL REFERENCES finance.bank_account(id),
    transaction_date    DATE          NOT NULL,
    type                VARCHAR(20)   NOT NULL
                            CHECK (type IN ('deposit','withdrawal','payment','receipt')),
    amount              NUMERIC(15,2) NOT NULL,
    description         TEXT,
    source_type         VARCHAR(50),
    source_id           UUID,
    is_reconciled       BOOLEAN       NOT NULL DEFAULT false,
    statement_reference VARCHAR(100),
    created_by          UUID,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_bt_company ON finance.bank_transaction(company_id);
CREATE INDEX idx_bt_account ON finance.bank_transaction(bank_account_id);

-- Document sequence for supplier payments
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'SUPPLIER_PAYMENT', 'PAY', 1, true, 2026);
