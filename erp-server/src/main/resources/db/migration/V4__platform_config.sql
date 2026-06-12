CREATE TABLE platform.app_setting (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id  UUID         REFERENCES platform.company(id),
    key         VARCHAR(200) NOT NULL,
    value       TEXT,
    value_type  VARCHAR(50)  NOT NULL DEFAULT 'string',
    description VARCHAR(500),
    UNIQUE (company_id, key)
);

CREATE TABLE platform.document_sequence (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   UUID         REFERENCES platform.company(id),
    doc_type     VARCHAR(100) NOT NULL,
    prefix       VARCHAR(20)  NOT NULL,
    next_number  INTEGER      NOT NULL DEFAULT 1,
    year_reset   BOOLEAN      NOT NULL DEFAULT true,
    current_year INTEGER,
    UNIQUE (company_id, doc_type)
);

CREATE INDEX idx_app_setting_company   ON platform.app_setting(company_id);
CREATE INDEX idx_doc_sequence_company  ON platform.document_sequence(company_id);
