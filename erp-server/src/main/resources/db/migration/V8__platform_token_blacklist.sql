CREATE TABLE platform.token_blacklist (
    jti        UUID        PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_token_blacklist_expires ON platform.token_blacklist(expires_at);
