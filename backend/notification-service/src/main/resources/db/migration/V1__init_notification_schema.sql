CREATE TABLE notification_templates (
    id              VARCHAR(36)  NOT NULL,
    event_type      VARCHAR(64)  NOT NULL,
    channel         VARCHAR(20)  NOT NULL,
    title_template  VARCHAR(200) NOT NULL,
    body_template   VARCHAR(1000) NOT NULL,
    default_severity VARCHAR(20) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP(6) NOT NULL,
    updated_at      TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_nt_event_channel UNIQUE (event_type, channel)
);

CREATE TABLE notifications (
    id              VARCHAR(36)  NOT NULL,
    recipient_id    VARCHAR(36)  NOT NULL,
    event_id        VARCHAR(64),
    event_type      VARCHAR(64)  NOT NULL,
    channel         VARCHAR(20)  NOT NULL,
    severity        VARCHAR(20)  NOT NULL,
    title           VARCHAR(200) NOT NULL,
    message         VARCHAR(1000) NOT NULL,
    reference_type  VARCHAR(64),
    reference_id    VARCHAR(64),
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMP(6),
    delivery_status VARCHAR(20)  NOT NULL,
    correlation_id  VARCHAR(64),
    created_at      TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_notif_recipient_created (recipient_id, created_at),
    INDEX idx_notif_recipient_read (recipient_id, is_read),
    INDEX idx_notif_event_id (event_id)
);

CREATE TABLE notification_preferences (
    id              VARCHAR(36)  NOT NULL,
    user_id         VARCHAR(36)  NOT NULL,
    event_type      VARCHAR(64)  NOT NULL,
    in_app_enabled  BOOLEAN      NOT NULL DEFAULT TRUE,
    email_enabled   BOOLEAN      NOT NULL DEFAULT FALSE,
    updated_at      TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_np_user_event UNIQUE (user_id, event_type)
);

CREATE TABLE notification_delivery_attempts (
    id              VARCHAR(36)  NOT NULL,
    notification_id VARCHAR(36)  NOT NULL,
    channel         VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    error_message   VARCHAR(500),
    attempted_at    TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_nda_notification FOREIGN KEY (notification_id) REFERENCES notifications (id),
    INDEX idx_nda_notification (notification_id)
);

CREATE TABLE notification_consumer_inbox (
    event_id        VARCHAR(64)  NOT NULL,
    topic           VARCHAR(128) NOT NULL,
    event_type      VARCHAR(64)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    error_message   VARCHAR(500),
    received_at     TIMESTAMP(6) NOT NULL,
    processed_at    TIMESTAMP(6),
    PRIMARY KEY (event_id)
);

INSERT INTO notification_templates (id, event_type, channel, title_template, body_template, default_severity, active, created_at, updated_at) VALUES
('tpl-po-submitted', 'PurchaseOrderSubmitted', 'IN_APP', 'PO Submitted for Approval', 'Purchase order {{poNumber}} has been submitted for approval.', 'INFO', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-po-approved', 'PurchaseOrderApproved', 'IN_APP', 'PO Approved', 'Purchase order {{poNumber}} has been approved.', 'SUCCESS', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-po-rejected', 'PurchaseOrderRejected', 'IN_APP', 'PO Rejected', 'Purchase order {{poNumber}} was rejected.', 'WARNING', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-po-cancelled', 'PurchaseOrderCancelled', 'IN_APP', 'PO Cancelled', 'Purchase order {{poNumber}} has been cancelled.', 'WARNING', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-po-partial', 'PurchaseOrderPartiallyReceived', 'IN_APP', 'PO Partially Received', 'Purchase order {{poNumber}} was partially received via {{grnNumber}}.', 'INFO', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-po-full', 'PurchaseOrderFullyReceived', 'IN_APP', 'PO Fully Received', 'Purchase order {{poNumber}} has been fully received via {{grnNumber}}.', 'SUCCESS', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-grn-accepted', 'GoodsReceivingNoteAccepted', 'IN_APP', 'GRN Accepted', 'Goods receiving note {{grnNumber}} has been accepted.', 'SUCCESS', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-grn-rejected', 'GoodsReceivingNoteRejected', 'IN_APP', 'GRN Rejected', 'Goods receiving note {{grnNumber}} has been rejected.', 'ERROR', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('tpl-inv-low', 'LowStockDetected', 'IN_APP', 'Low Stock Alert', 'Inventory balance fell below configured threshold.', 'WARNING', TRUE, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6));
