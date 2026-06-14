-- Add ISSUE source type and allow system-posted entries (posted_by nullable)
ALTER TABLE finance.journal_entry
    DROP CONSTRAINT journal_entry_source_type_check;

ALTER TABLE finance.journal_entry
    ADD CONSTRAINT journal_entry_source_type_check
        CHECK (source_type IN ('GRN','ISSUE','SUPPLIER_PAYMENT','PAYROLL','PETTY_CASH',
                               'PETTY_CASH_REPLENISHMENT','BANK','ADJUSTMENT'));

ALTER TABLE finance.journal_entry
    ALTER COLUMN posted_by DROP NOT NULL;
