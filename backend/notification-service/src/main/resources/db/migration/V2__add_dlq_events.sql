CREATE TABLE notification_dlq_events (
    id              VARCHAR(36)   NOT NULL,
    event_id        VARCHAR(64)   NOT NULL,
    topic           VARCHAR(128)  NOT NULL,
    event_type      VARCHAR(64)   NOT NULL,
    payload         TEXT          NOT NULL,
    failure_reason  VARCHAR(1000) NOT NULL,
    status          VARCHAR(24)   NOT NULL DEFAULT 'DEAD_LETTERED',
    replay_count    INT           NOT NULL DEFAULT 0,
    failed_at       TIMESTAMP(6)  NOT NULL,
    last_replayed_at TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_dlq_event_id UNIQUE (event_id),
    INDEX idx_dlq_status_failed (status, failed_at)
);

CREATE TABLE notification_dlq_replay_history (
    id              VARCHAR(36)   NOT NULL,
    dlq_record_id   VARCHAR(36)   NOT NULL,
    event_id        VARCHAR(64)   NOT NULL,
    replayed_by     VARCHAR(36)   NOT NULL,
    outcome         VARCHAR(24)   NOT NULL,
    error_message   VARCHAR(1000),
    replayed_at     TIMESTAMP(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dlq_rh_record FOREIGN KEY (dlq_record_id) REFERENCES notification_dlq_events (id),
    INDEX idx_dlq_rh_record (dlq_record_id)
);
