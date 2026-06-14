-- Stock Adjustments
CREATE TABLE inventory.stock_adjustment (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID        NOT NULL,
    adjustment_number   VARCHAR(50) NOT NULL,
    store_id            UUID        NOT NULL REFERENCES inventory.store(id),
    adjustment_date     DATE        NOT NULL,
    reason_code         VARCHAR(30) NOT NULL
                            CHECK (reason_code IN ('damage','loss','count_correction','expiry','other')),
    reason_detail       TEXT,
    status              VARCHAR(30) NOT NULL DEFAULT 'pending_approval'
                            CHECK (status IN ('pending_approval','approved','rejected','voided')),
    approval_instance_id UUID,
    created_by          UUID,
    created_at          TIMESTAMPTZ
);

CREATE INDEX idx_stock_adj_company ON inventory.stock_adjustment(company_id);
CREATE INDEX idx_stock_adj_store   ON inventory.stock_adjustment(store_id);
CREATE INDEX idx_stock_adj_status  ON inventory.stock_adjustment(status);

CREATE TABLE inventory.stock_adjustment_line (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    adjustment_id   UUID          NOT NULL REFERENCES inventory.stock_adjustment(id),
    item_id         UUID          NOT NULL,
    qty_change      NUMERIC(15,3) NOT NULL,
    unit_cost       NUMERIC(15,2) NOT NULL,
    current_balance NUMERIC(15,3) NOT NULL,
    line_number     INTEGER       NOT NULL
);

CREATE INDEX idx_stock_adj_line_adj ON inventory.stock_adjustment_line(adjustment_id);

-- Document sequence for STOCK_ADJUSTMENT
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'STOCK_ADJUSTMENT', 'ADJ', 1, true, 2026);

-- Approval workflow: System Admin approves all stock adjustments
INSERT INTO platform.approval_workflow (id, company_id, document_type, name, is_active)
VALUES ('00000000-0000-0000-0000-000000000022',
        '00000000-0000-0000-0000-000000000001',
        'STOCK_ADJUSTMENT',
        'Stock Adjustment Approval',
        true);

INSERT INTO platform.approval_step (workflow_id, step_order, label, approver_role_id)
VALUES ('00000000-0000-0000-0000-000000000022', 1,
        'System Admin Approval',
        '00000000-0000-0000-0000-000000000010');
