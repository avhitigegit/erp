CREATE TABLE platform.audit_log (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID,
    entity_type     VARCHAR(100) NOT NULL,
    entity_id       UUID         NOT NULL,
    action          VARCHAR(50)  NOT NULL,
    before_json     JSONB,
    after_json      JSONB,
    actor_id        UUID,
    actor_username  VARCHAR(100),
    ip_address      VARCHAR(50),
    occurred_at     TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_audit_log_entity     ON platform.audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_log_actor      ON platform.audit_log(actor_id);
CREATE INDEX idx_audit_log_occurred   ON platform.audit_log(occurred_at DESC);

CREATE TABLE platform.notification (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id          UUID,
    recipient_user_id   UUID,
    channel             VARCHAR(10)  NOT NULL
                            CHECK (channel IN ('email', 'sms')),
    template_key        VARCHAR(200) NOT NULL,
    payload             JSONB,
    status              VARCHAR(50)  NOT NULL DEFAULT 'pending',
    sent_at             TIMESTAMPTZ,
    error_message       TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notification_recipient ON platform.notification(recipient_user_id);
CREATE INDEX idx_notification_status    ON platform.notification(status);
