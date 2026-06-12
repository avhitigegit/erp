CREATE TABLE platform.attachment (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID         NOT NULL,
    owner_type          VARCHAR(100) NOT NULL,
    owner_id            UUID         NOT NULL,
    s3_key              VARCHAR(500) NOT NULL,
    original_filename   VARCHAR(500) NOT NULL,
    content_type        VARCHAR(200),
    size_bytes          BIGINT,
    uploaded_by         UUID         NOT NULL,
    uploaded_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_attachment_owner   ON platform.attachment(owner_type, owner_id);
CREATE INDEX idx_attachment_company ON platform.attachment(company_id);
