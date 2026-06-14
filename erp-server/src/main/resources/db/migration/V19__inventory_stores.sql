CREATE TABLE inventory.store (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID         NOT NULL,
    code            VARCHAR(50)  NOT NULL,
    name            VARCHAR(255) NOT NULL,
    type            VARCHAR(20)  NOT NULL CHECK (type IN ('head_office','site')),
    project_site_id UUID,
    address         TEXT,
    status          VARCHAR(20)  NOT NULL DEFAULT 'active',
    UNIQUE(company_id, code)
);

CREATE INDEX idx_store_company ON inventory.store(company_id);
CREATE INDEX idx_store_site    ON inventory.store(project_site_id);
