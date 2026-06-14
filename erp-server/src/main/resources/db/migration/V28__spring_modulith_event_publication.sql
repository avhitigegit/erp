-- Spring Modulith event publication log (replayable async event store)
-- Lives in the platform schema because that is the JPA default_schema
CREATE TABLE platform.event_publication (
    id               UUID         NOT NULL,
    listener_id      VARCHAR(512) NOT NULL,
    event_type       VARCHAR(512) NOT NULL,
    serialized_event TEXT         NOT NULL,
    publication_date TIMESTAMPTZ  NOT NULL,
    completion_date  TIMESTAMPTZ,
    CONSTRAINT pk_event_publication PRIMARY KEY (id)
);

CREATE INDEX idx_event_pub_completion ON platform.event_publication (completion_date);
CREATE INDEX idx_event_pub_listener   ON platform.event_publication (listener_id);
