CREATE TABLE inventory.grn (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id    UUID        NOT NULL,
    grn_number    VARCHAR(50) NOT NULL,
    po_id         UUID        REFERENCES procurement.purchase_order(id),
    supplier_id   UUID        NOT NULL,
    store_id      UUID        NOT NULL REFERENCES inventory.store(id),
    received_date DATE        NOT NULL,
    received_by   UUID        NOT NULL,
    payment_type  VARCHAR(20) NOT NULL DEFAULT 'cash',
    status        VARCHAR(20) NOT NULL DEFAULT 'draft'
                      CHECK (status IN ('draft','confirmed','voided')),
    notes         TEXT,
    created_by    UUID,
    created_at    TIMESTAMPTZ,
    updated_by    UUID,
    updated_at    TIMESTAMPTZ
);

CREATE INDEX idx_grn_company  ON inventory.grn(company_id);
CREATE INDEX idx_grn_po       ON inventory.grn(po_id);
CREATE INDEX idx_grn_supplier ON inventory.grn(supplier_id);
CREATE INDEX idx_grn_store    ON inventory.grn(store_id);
CREATE INDEX idx_grn_status   ON inventory.grn(status);

CREATE TABLE inventory.grn_line (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    grn_id           UUID          NOT NULL REFERENCES inventory.grn(id),
    po_line_id       UUID,
    item_id          UUID          NOT NULL,
    qty_received     NUMERIC(15,3) NOT NULL,
    unit_cost        NUMERIC(15,2) NOT NULL,
    line_total       NUMERIC(15,2) NOT NULL,
    discrepancy_note VARCHAR(500),
    line_number      INTEGER       NOT NULL
);

CREATE INDEX idx_grn_line_grn ON inventory.grn_line(grn_id);
