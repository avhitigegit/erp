CREATE TABLE platform.approval_workflow (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID         NOT NULL REFERENCES platform.company(id),
    document_type   VARCHAR(100) NOT NULL,
    name            VARCHAR(255) NOT NULL,
    is_active       BOOLEAN      NOT NULL DEFAULT true,
    UNIQUE (company_id, document_type)
);

CREATE TABLE platform.approval_step (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    workflow_id         UUID          NOT NULL REFERENCES platform.approval_workflow(id),
    step_order          INTEGER       NOT NULL,
    label               VARCHAR(255)  NOT NULL,
    approver_role_id    UUID          REFERENCES platform.role(id),
    approver_user_id    UUID          REFERENCES platform.app_user(id),
    min_amount          NUMERIC(15,2),
    max_amount          NUMERIC(15,2)
);

CREATE TABLE platform.approval_instance (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID         NOT NULL,
    document_type   VARCHAR(100) NOT NULL,
    document_id     UUID         NOT NULL,
    document_number VARCHAR(100),
    current_step    INTEGER      NOT NULL DEFAULT 1,
    status          VARCHAR(50)  NOT NULL DEFAULT 'pending'
                        CHECK (status IN ('pending', 'approved', 'rejected', 'cancelled')),
    created_by      UUID         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    completed_at    TIMESTAMPTZ
);

CREATE TABLE platform.approval_action (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    instance_id  UUID         NOT NULL REFERENCES platform.approval_instance(id),
    step_order   INTEGER      NOT NULL,
    actor_id     UUID         NOT NULL,
    actor_name   VARCHAR(255),
    decision     VARCHAR(20)  NOT NULL
                     CHECK (decision IN ('approved', 'rejected', 'delegated')),
    comment      TEXT,
    decided_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_approval_instance_doc    ON platform.approval_instance(document_type, document_id);
CREATE INDEX idx_approval_instance_status ON platform.approval_instance(status);
CREATE INDEX idx_approval_action_instance ON platform.approval_action(instance_id);
CREATE INDEX idx_approval_step_workflow   ON platform.approval_step(workflow_id);
