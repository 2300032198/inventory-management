-- StockFlow Purchase Order Service initial schema (MySQL 8.4 & H2 MySQL-mode compatible)

-- Database-backed concurrency-safe sequence allocation for human-readable PO/PR/GRN numbers
CREATE TABLE procurement_sequences (
    sequence_name VARCHAR(64) NOT NULL,
    next_value BIGINT NOT NULL DEFAULT 1,
    CONSTRAINT pk_procurement_sequences PRIMARY KEY (sequence_name)
);

INSERT INTO procurement_sequences (sequence_name, next_value) VALUES
    ('PR', 1),
    ('PO', 1),
    ('GRN', 1);

CREATE TABLE purchase_requisitions (
    id VARCHAR(36) NOT NULL,
    requisition_number VARCHAR(64) NOT NULL,
    requester_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NULL,
    status VARCHAR(32) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    estimated_total DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    notes VARCHAR(1000) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(36) NULL,
    updated_by VARCHAR(36) NULL,
    CONSTRAINT pk_purchase_requisitions PRIMARY KEY (id),
    CONSTRAINT uk_requisition_number UNIQUE (requisition_number)
);

CREATE INDEX idx_pr_status ON purchase_requisitions (status);
CREATE INDEX idx_pr_requester ON purchase_requisitions (requester_id);

CREATE TABLE purchase_requisition_items (
    id VARCHAR(36) NOT NULL,
    requisition_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    supplier_id VARCHAR(36) NULL,
    unit_of_measure VARCHAR(32) NOT NULL DEFAULT 'EACH',
    requested_quantity DECIMAL(19, 4) NOT NULL,
    estimated_unit_price DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_purchase_requisition_items PRIMARY KEY (id),
    CONSTRAINT fk_pr_item_req FOREIGN KEY (requisition_id) REFERENCES purchase_requisitions (id),
    CONSTRAINT chk_pr_item_qty_pos CHECK (requested_quantity > 0),
    CONSTRAINT chk_pr_item_price_nonneg CHECK (estimated_unit_price >= 0)
);

CREATE INDEX idx_pr_item_req ON purchase_requisition_items (requisition_id);

CREATE TABLE purchase_orders (
    id VARCHAR(36) NOT NULL,
    po_number VARCHAR(64) NOT NULL,
    requisition_id VARCHAR(36) NULL,
    supplier_id VARCHAR(36) NOT NULL,
    supplier_name_snapshot VARCHAR(200) NULL,
    delivery_warehouse_id VARCHAR(36) NOT NULL,
    warehouse_name_snapshot VARCHAR(200) NULL,
    order_date DATE NOT NULL,
    expected_delivery_date DATE NULL,
    currency VARCHAR(3) NOT NULL,
    subtotal_amount DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    tax_amount DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    discount_amount DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    total_amount DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    payment_terms VARCHAR(100) NULL,
    delivery_instructions VARCHAR(1000) NULL,
    notes VARCHAR(2000) NULL,
    status VARCHAR(32) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(36) NULL,
    updated_by VARCHAR(36) NULL,
    CONSTRAINT pk_purchase_orders PRIMARY KEY (id),
    CONSTRAINT uk_po_number UNIQUE (po_number),
    CONSTRAINT chk_po_total_nonneg CHECK (total_amount >= 0)
);

CREATE INDEX idx_po_status ON purchase_orders (status);
CREATE INDEX idx_po_supplier ON purchase_orders (supplier_id);
CREATE INDEX idx_po_warehouse ON purchase_orders (delivery_warehouse_id);
CREATE INDEX idx_po_created_by ON purchase_orders (created_by);

CREATE TABLE purchase_order_items (
    id VARCHAR(36) NOT NULL,
    purchase_order_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    product_sku_snapshot VARCHAR(64) NULL,
    product_name_snapshot VARCHAR(200) NULL,
    unit_of_measure VARCHAR(32) NOT NULL DEFAULT 'EACH',
    ordered_quantity DECIMAL(19, 4) NOT NULL,
    received_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    unit_price DECIMAL(19, 4) NOT NULL,
    tax_rate DECIMAL(7, 4) NOT NULL DEFAULT 0.0000,
    line_discount DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    line_total DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_purchase_order_items PRIMARY KEY (id),
    CONSTRAINT fk_po_item_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders (id),
    CONSTRAINT chk_po_item_qty_pos CHECK (ordered_quantity > 0),
    CONSTRAINT chk_po_item_received_nonneg CHECK (received_quantity >= 0),
    CONSTRAINT chk_po_item_price_nonneg CHECK (unit_price >= 0)
);

CREATE INDEX idx_po_item_po ON purchase_order_items (purchase_order_id);
CREATE INDEX idx_po_item_product ON purchase_order_items (product_id);

CREATE TABLE purchase_order_approvals (
    id VARCHAR(36) NOT NULL,
    purchase_order_id VARCHAR(36) NOT NULL,
    approver_id VARCHAR(36) NOT NULL,
    decision VARCHAR(32) NOT NULL,
    comments VARCHAR(1000) NULL,
    approval_sequence INT NOT NULL,
    po_version BIGINT NOT NULL,
    decided_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_po_approvals PRIMARY KEY (id),
    CONSTRAINT fk_po_approval_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders (id)
);

CREATE INDEX idx_po_approval_po ON purchase_order_approvals (purchase_order_id, approval_sequence);

CREATE TABLE purchase_order_status_history (
    id VARCHAR(36) NOT NULL,
    purchase_order_id VARCHAR(36) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    changed_by VARCHAR(36) NULL,
    reason VARCHAR(1000) NULL,
    correlation_id VARCHAR(64) NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_po_status_history PRIMARY KEY (id),
    CONSTRAINT fk_po_history_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders (id)
);

CREATE INDEX idx_po_history_po ON purchase_order_status_history (purchase_order_id, changed_at);

CREATE TABLE goods_receiving_notes (
    id VARCHAR(36) NOT NULL,
    grn_number VARCHAR(64) NOT NULL,
    purchase_order_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    status VARCHAR(32) NOT NULL,
    received_by VARCHAR(36) NULL,
    inspected_by VARCHAR(36) NULL,
    received_at TIMESTAMP NULL,
    inspected_at TIMESTAMP NULL,
    notes VARCHAR(1000) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_goods_receiving_notes PRIMARY KEY (id),
    CONSTRAINT uk_grn_number UNIQUE (grn_number),
    CONSTRAINT fk_grn_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders (id)
);

CREATE INDEX idx_grn_po ON goods_receiving_notes (purchase_order_id);
CREATE INDEX idx_grn_status ON goods_receiving_notes (status);

CREATE TABLE goods_receiving_note_items (
    id VARCHAR(36) NOT NULL,
    grn_id VARCHAR(36) NOT NULL,
    purchase_order_item_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    destination_bin_id VARCHAR(36) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL DEFAULT 'EACH',
    received_quantity DECIMAL(19, 4) NOT NULL,
    accepted_quantity DECIMAL(19, 4) NOT NULL,
    rejected_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    damaged_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    batch_number VARCHAR(64) NULL,
    expiry_date DATE NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_grn_items PRIMARY KEY (id),
    CONSTRAINT fk_grn_item_grn FOREIGN KEY (grn_id) REFERENCES goods_receiving_notes (id),
    CONSTRAINT fk_grn_item_po_item FOREIGN KEY (purchase_order_item_id) REFERENCES purchase_order_items (id),
    CONSTRAINT chk_grn_item_nonneg CHECK (received_quantity >= 0 AND accepted_quantity >= 0 AND rejected_quantity >= 0 AND damaged_quantity >= 0)
);

CREATE INDEX idx_grn_item_grn ON goods_receiving_note_items (grn_id);

-- Tracks asynchronous / retryable InventoryService receipt calls per accepted GRN item
CREATE TABLE purchase_order_receipts (
    id VARCHAR(36) NOT NULL,
    grn_id VARCHAR(36) NOT NULL,
    grn_item_id VARCHAR(36) NOT NULL,
    purchase_order_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    bin_id VARCHAR(36) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    accepted_quantity DECIMAL(19, 4) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    integration_status VARCHAR(32) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP NULL,
    last_error VARCHAR(1000) NULL,
    inventory_balance_id VARCHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    CONSTRAINT pk_po_receipts PRIMARY KEY (id),
    CONSTRAINT uk_po_receipt_idempotency UNIQUE (idempotency_key),
    CONSTRAINT fk_po_receipt_grn FOREIGN KEY (grn_id) REFERENCES goods_receiving_notes (id)
);

CREATE INDEX idx_po_receipt_status ON purchase_order_receipts (integration_status, next_attempt_at);

CREATE TABLE purchase_order_idempotency (
    id VARCHAR(36) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response_status INT NOT NULL,
    response_payload TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_po_idempotency PRIMARY KEY (id),
    CONSTRAINT uk_po_idempotency_key_op UNIQUE (idempotency_key, operation_type)
);

CREATE TABLE purchase_order_outbox_events (
    event_id VARCHAR(36) NOT NULL,
    aggregate_id VARCHAR(36) NOT NULL,
    aggregate_version BIGINT NULL,
    event_type VARCHAR(64) NOT NULL,
    event_version INT NOT NULL DEFAULT 1,
    topic VARCHAR(128) NOT NULL,
    event_key VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP NULL,
    correlation_id VARCHAR(64) NULL,
    actor_id VARCHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    last_error VARCHAR(500) NULL,
    CONSTRAINT pk_po_outbox_events PRIMARY KEY (event_id)
);

CREATE INDEX idx_po_outbox_status ON purchase_order_outbox_events (status, created_at);
