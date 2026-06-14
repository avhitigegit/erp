CREATE TABLE procurement.supplier (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id        UUID         NOT NULL,
    code              VARCHAR(50)  NOT NULL,
    name              VARCHAR(255) NOT NULL,
    contact_person    VARCHAR(255),
    phone             VARCHAR(50),
    email             VARCHAR(255),
    address           TEXT,
    payment_terms     VARCHAR(20)  NOT NULL DEFAULT 'cash'
                          CHECK (payment_terms IN ('cash','credit')),
    credit_limit      NUMERIC(15,2),
    credit_days       INTEGER      DEFAULT 30,
    outstanding_balance NUMERIC(15,2) DEFAULT 0,
    rating_notes      TEXT,
    status            VARCHAR(20)  DEFAULT 'active',
    created_by        UUID,
    created_at        TIMESTAMPTZ,
    updated_by        UUID,
    updated_at        TIMESTAMPTZ,
    deleted           BOOLEAN      NOT NULL DEFAULT false,
    UNIQUE(company_id, code)
);

CREATE INDEX idx_supplier_company ON procurement.supplier(company_id);
