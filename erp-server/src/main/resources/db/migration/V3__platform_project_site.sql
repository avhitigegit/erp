CREATE TABLE platform.project_site (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id  UUID         NOT NULL REFERENCES platform.company(id),
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(255) NOT NULL,
    type        VARCHAR(50)  NOT NULL
                    CHECK (type IN ('exploration_site', 'project', 'office', 'vehicle_fleet')),
    status      VARCHAR(50)  NOT NULL DEFAULT 'active',
    created_by  UUID,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by  UUID,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted     BOOLEAN      NOT NULL DEFAULT false,
    UNIQUE (company_id, code)
);

CREATE INDEX idx_project_site_company ON platform.project_site(company_id);
