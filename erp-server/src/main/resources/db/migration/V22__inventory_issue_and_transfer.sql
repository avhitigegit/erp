-- Issue Notes
CREATE TABLE inventory.issue_note (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID        NOT NULL,
    issue_number    VARCHAR(50) NOT NULL,
    store_id        UUID        NOT NULL REFERENCES inventory.store(id),
    issued_to_type  VARCHAR(20) NOT NULL
                        CHECK (issued_to_type IN ('project_site','employee','vehicle','other')),
    issued_to_id    UUID,
    issued_to_label VARCHAR     NOT NULL,
    purpose         TEXT        NOT NULL,
    issued_date     DATE        NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'draft'
                        CHECK (status IN ('draft','issued','voided')),
    created_by      UUID,
    created_at      TIMESTAMPTZ,
    updated_by      UUID,
    updated_at      TIMESTAMPTZ
);

CREATE INDEX idx_issue_note_company ON inventory.issue_note(company_id);
CREATE INDEX idx_issue_note_store   ON inventory.issue_note(store_id);
CREATE INDEX idx_issue_note_status  ON inventory.issue_note(status);

CREATE TABLE inventory.issue_note_line (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    issue_note_id UUID          NOT NULL REFERENCES inventory.issue_note(id),
    item_id       UUID          NOT NULL,
    quantity      NUMERIC(15,3) NOT NULL,
    unit_cost     NUMERIC(15,2) NOT NULL,
    line_total    NUMERIC(15,2) NOT NULL,
    line_number   INTEGER       NOT NULL
);

CREATE INDEX idx_issue_note_line_note ON inventory.issue_note_line(issue_note_id);

-- Stock Transfers
CREATE TABLE inventory.stock_transfer (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID        NOT NULL,
    transfer_number VARCHAR(50) NOT NULL,
    from_store_id   UUID        NOT NULL REFERENCES inventory.store(id),
    to_store_id     UUID        NOT NULL REFERENCES inventory.store(id),
    transfer_date   DATE        NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'draft'
                        CHECK (status IN ('draft','completed','voided')),
    notes           TEXT,
    created_by      UUID,
    created_at      TIMESTAMPTZ
);

CREATE INDEX idx_stock_transfer_company    ON inventory.stock_transfer(company_id);
CREATE INDEX idx_stock_transfer_from_store ON inventory.stock_transfer(from_store_id);
CREATE INDEX idx_stock_transfer_to_store   ON inventory.stock_transfer(to_store_id);
CREATE INDEX idx_stock_transfer_status     ON inventory.stock_transfer(status);

CREATE TABLE inventory.stock_transfer_line (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_id UUID          NOT NULL REFERENCES inventory.stock_transfer(id),
    item_id     UUID          NOT NULL,
    quantity    NUMERIC(15,3) NOT NULL,
    unit_cost   NUMERIC(15,2) NOT NULL,
    line_number INTEGER       NOT NULL
);

CREATE INDEX idx_stock_transfer_line_transfer ON inventory.stock_transfer_line(transfer_id);

-- Document sequences for new doc types
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'ISSUE_NOTE',     'ISN', 1, true, 2026),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'STOCK_TRANSFER', 'TRF', 1, true, 2026);
