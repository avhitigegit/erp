-- Append-only stock movement journal
CREATE TABLE inventory.stock_ledger (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id       UUID          NOT NULL,
    item_id          UUID          NOT NULL,
    store_id         UUID          NOT NULL REFERENCES inventory.store(id),
    transaction_date TIMESTAMPTZ   NOT NULL,
    doc_type         VARCHAR(20)   NOT NULL
                         CHECK (doc_type IN ('GRN','ISSUE','TRANSFER_IN','TRANSFER_OUT','ADJUSTMENT','RETURN')),
    doc_id           UUID          NOT NULL,
    doc_line_id      UUID,
    qty_in           NUMERIC(15,3) NOT NULL DEFAULT 0,
    qty_out          NUMERIC(15,3) NOT NULL DEFAULT 0,
    unit_cost        NUMERIC(15,2) NOT NULL,
    running_balance  NUMERIC(15,3) NOT NULL,
    running_avg_cost NUMERIC(15,2) NOT NULL,
    notes            VARCHAR(500),
    created_by       UUID          NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_stock_ledger_item_store ON inventory.stock_ledger(item_id, store_id);
CREATE INDEX idx_stock_ledger_doc        ON inventory.stock_ledger(doc_id);
CREATE INDEX idx_stock_ledger_date       ON inventory.stock_ledger(transaction_date);

-- Denormalised balance cache (updated by StockLedgerService, never directly)
CREATE TABLE inventory.stock_balance (
    id           UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   UUID          NOT NULL,
    item_id      UUID          NOT NULL,
    store_id     UUID          NOT NULL REFERENCES inventory.store(id),
    qty_on_hand  NUMERIC(15,3) NOT NULL DEFAULT 0,
    avg_cost     NUMERIC(15,2) NOT NULL DEFAULT 0,
    last_updated TIMESTAMPTZ   NOT NULL,
    UNIQUE(item_id, store_id)
);

CREATE INDEX idx_stock_balance_item  ON inventory.stock_balance(item_id);
CREATE INDEX idx_stock_balance_store ON inventory.stock_balance(store_id);
