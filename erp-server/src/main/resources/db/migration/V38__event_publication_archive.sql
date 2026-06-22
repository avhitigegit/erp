-- Spring Modulith event publication archive table (required by spring-modulith >= 1.3)
-- Stores completed/failed event publications that have been moved out of the live table
CREATE TABLE platform.event_publication_archive (
    id               UUID         NOT NULL,
    listener_id      VARCHAR(512) NOT NULL,
    event_type       VARCHAR(512) NOT NULL,
    serialized_event TEXT         NOT NULL,
    publication_date TIMESTAMPTZ  NOT NULL,
    completion_date  TIMESTAMPTZ,
    CONSTRAINT pk_event_publication_archive PRIMARY KEY (id)
);

CREATE INDEX idx_event_pub_arch_completion ON platform.event_publication_archive (completion_date);
CREATE INDEX idx_event_pub_arch_listener   ON platform.event_publication_archive (listener_id);
