CREATE TABLE procurement.purchase_requisition (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id           UUID         NOT NULL,
    pr_number            VARCHAR(50)  NOT NULL,
    requester_id         UUID         NOT NULL,
    project_site_id      UUID,
    needed_by            DATE         NOT NULL,
    purpose              TEXT         NOT NULL,
    status               VARCHAR(30)  NOT NULL DEFAULT 'draft'
                             CHECK (status IN ('draft','pending_approval','approved','rejected',
                                               'rfq_in_progress','po_raised','cancelled')),
    approval_instance_id UUID,
    notes                TEXT,
    created_by           UUID,
    created_at           TIMESTAMPTZ,
    updated_by           UUID,
    updated_at           TIMESTAMPTZ
);

CREATE INDEX idx_pr_company       ON procurement.purchase_requisition(company_id);
CREATE INDEX idx_pr_requester     ON procurement.purchase_requisition(requester_id);
CREATE INDEX idx_pr_project_site  ON procurement.purchase_requisition(project_site_id);
CREATE INDEX idx_pr_status        ON procurement.purchase_requisition(status);

CREATE TABLE procurement.purchase_requisition_line (
    id                   UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    requisition_id       UUID          NOT NULL
                             REFERENCES procurement.purchase_requisition(id),
    item_id              UUID          NOT NULL,
    quantity             NUMERIC(15,3) NOT NULL,
    unit_of_measure      VARCHAR(50),
    estimated_unit_price NUMERIC(15,2),
    notes                TEXT,
    line_number          INTEGER       NOT NULL
);

CREATE INDEX idx_pr_line_requisition ON procurement.purchase_requisition_line(requisition_id);
