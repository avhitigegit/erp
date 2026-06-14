CREATE TABLE procurement.purchase_order (
    id                     UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id             UUID          NOT NULL,
    po_number              VARCHAR(50)   NOT NULL,
    supplier_id            UUID          NOT NULL
                               REFERENCES procurement.supplier(id),
    requisition_id         UUID
                               REFERENCES procurement.purchase_requisition(id),
    quotation_id           UUID
                               REFERENCES procurement.quotation(id),
    payment_type           VARCHAR(20)   NOT NULL
                               CHECK (payment_type IN ('cash','credit')),
    credit_days            INTEGER,
    order_date             DATE          NOT NULL,
    expected_delivery_date DATE,
    total_amount           NUMERIC(15,2) NOT NULL,
    is_direct_purchase     BOOLEAN       NOT NULL DEFAULT false,
    status                 VARCHAR(30)   NOT NULL DEFAULT 'draft'
                               CHECK (status IN ('draft','issued','partially_received',
                                                  'received','cancelled','closed')),
    notes                  TEXT,
    created_by             UUID,
    created_at             TIMESTAMPTZ,
    updated_by             UUID,
    updated_at             TIMESTAMPTZ
);

CREATE INDEX idx_po_company   ON procurement.purchase_order(company_id);
CREATE INDEX idx_po_supplier  ON procurement.purchase_order(supplier_id);
CREATE INDEX idx_po_status    ON procurement.purchase_order(status);

CREATE TABLE procurement.purchase_order_line (
    id                UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    po_id             UUID          NOT NULL
                          REFERENCES procurement.purchase_order(id),
    pr_line_id        UUID
                          REFERENCES procurement.purchase_requisition_line(id),
    item_id           UUID          NOT NULL,
    quantity_ordered  NUMERIC(15,3) NOT NULL,
    quantity_received NUMERIC(15,3) NOT NULL DEFAULT 0,
    unit_price        NUMERIC(15,2) NOT NULL,
    line_total        NUMERIC(15,2) NOT NULL,
    unit_of_measure   VARCHAR(50),
    line_number       INTEGER       NOT NULL
);

CREATE INDEX idx_po_line_po ON procurement.purchase_order_line(po_id);
