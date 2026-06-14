CREATE TABLE procurement.quotation (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID        NOT NULL,
    requisition_id  UUID        NOT NULL
                        REFERENCES procurement.purchase_requisition(id),
    supplier_id     UUID        NOT NULL
                        REFERENCES procurement.supplier(id),
    quote_date      DATE        NOT NULL,
    validity_date   DATE,
    payment_terms   VARCHAR(20) NOT NULL
                        CHECK (payment_terms IN ('cash','credit')),
    credit_days     INTEGER,
    notes           TEXT,
    status          VARCHAR(20) DEFAULT 'active',
    created_by      UUID,
    created_at      TIMESTAMPTZ
);

CREATE INDEX idx_quotation_company     ON procurement.quotation(company_id);
CREATE INDEX idx_quotation_requisition ON procurement.quotation(requisition_id);
CREATE INDEX idx_quotation_supplier    ON procurement.quotation(supplier_id);

CREATE TABLE procurement.quotation_line (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_id  UUID          NOT NULL
                      REFERENCES procurement.quotation(id),
    pr_line_id    UUID          NOT NULL
                      REFERENCES procurement.purchase_requisition_line(id),
    unit_price    NUMERIC(15,2) NOT NULL,
    remarks       VARCHAR(500)
);

CREATE INDEX idx_quotation_line_quotation ON procurement.quotation_line(quotation_id);

CREATE TABLE procurement.quotation_selection (
    id                   UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id           UUID        NOT NULL,
    requisition_id       UUID        NOT NULL
                             REFERENCES procurement.purchase_requisition(id),
    selected_quotation_id UUID       NOT NULL
                             REFERENCES procurement.quotation(id),
    is_lowest_price      BOOLEAN     NOT NULL,
    justification        TEXT,
    selected_by          UUID        NOT NULL,
    selected_at          TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_quotation_selection_requisition ON procurement.quotation_selection(requisition_id);
