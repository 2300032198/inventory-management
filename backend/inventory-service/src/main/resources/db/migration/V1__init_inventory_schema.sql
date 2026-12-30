-- StockFlow InventoryService initial schema (MySQL 8.4 & H2 MySQL-mode compatible)

CREATE TABLE inventory_balances (
    id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    bin_id VARCHAR(36) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    on_hand_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    reserved_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_inventory_balances PRIMARY KEY (id),
    CONSTRAINT uk_inventory_balance_product_bin UNIQUE (product_id, bin_id),
    CONSTRAINT chk_balance_on_hand_nonneg CHECK (on_hand_quantity >= 0),
    CONSTRAINT chk_balance_reserved_nonneg CHECK (reserved_quantity >= 0),
    CONSTRAINT chk_balance_reserved_le_on_hand CHECK (reserved_quantity <= on_hand_quantity)
);

CREATE INDEX idx_inv_bal_product ON inventory_balances (product_id);
CREATE INDEX idx_inv_bal_warehouse ON inventory_balances (warehouse_id);
CREATE INDEX idx_inv_bal_bin ON inventory_balances (bin_id);

-- Authoritative immutable movement ledger
CREATE TABLE stock_ledger (
    id VARCHAR(36) NOT NULL,
    movement_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    bin_id VARCHAR(36) NOT NULL,
    movement_type VARCHAR(40) NOT NULL,
    quantity_delta DECIMAL(19, 4) NOT NULL,
    quantity_before DECIMAL(19, 4) NOT NULL,
    quantity_after DECIMAL(19, 4) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    reference_type VARCHAR(64) NULL,
    reference_id VARCHAR(64) NULL,
    correlation_id VARCHAR(64) NULL,
    idempotency_key VARCHAR(128) NULL,
    reason_code VARCHAR(64) NULL,
    notes VARCHAR(1000) NULL,
    actor_id VARCHAR(36) NULL,
    occurred_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_stock_ledger PRIMARY KEY (id),
    CONSTRAINT uk_stock_ledger_movement_id UNIQUE (movement_id)
);

CREATE INDEX idx_ledger_product_time ON stock_ledger (product_id, occurred_at);
CREATE INDEX idx_ledger_warehouse_time ON stock_ledger (warehouse_id, occurred_at);
CREATE INDEX idx_ledger_bin_time ON stock_ledger (bin_id, occurred_at);
CREATE INDEX idx_ledger_reference ON stock_ledger (reference_type, reference_id);

CREATE TABLE inventory_reservations (
    id VARCHAR(36) NOT NULL,
    reservation_number VARCHAR(64) NOT NULL,
    reference_type VARCHAR(64) NOT NULL,
    reference_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    expires_at TIMESTAMP NULL,
    created_by VARCHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_inventory_reservations PRIMARY KEY (id),
    CONSTRAINT uk_reservation_number UNIQUE (reservation_number)
);

CREATE INDEX idx_reservation_status_expires ON inventory_reservations (status, expires_at);
CREATE INDEX idx_reservation_ref ON inventory_reservations (reference_type, reference_id);

CREATE TABLE inventory_reservation_items (
    id VARCHAR(36) NOT NULL,
    reservation_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    bin_id VARCHAR(36) NOT NULL,
    requested_quantity DECIMAL(19, 4) NOT NULL,
    reserved_quantity DECIMAL(19, 4) NOT NULL,
    consumed_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    released_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    unit_of_measure VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_inventory_reservation_items PRIMARY KEY (id),
    CONSTRAINT fk_res_item_reservation FOREIGN KEY (reservation_id) REFERENCES inventory_reservations (id)
);

CREATE INDEX idx_res_item_reservation ON inventory_reservation_items (reservation_id);
CREATE INDEX idx_res_item_product_bin ON inventory_reservation_items (product_id, bin_id);

CREATE TABLE stock_transfers (
    id VARCHAR(36) NOT NULL,
    transfer_number VARCHAR(64) NOT NULL,
    source_warehouse_id VARCHAR(36) NOT NULL,
    destination_warehouse_id VARCHAR(36) NOT NULL,
    status VARCHAR(32) NOT NULL,
    reason VARCHAR(500) NULL,
    requested_by VARCHAR(36) NULL,
    approved_by VARCHAR(36) NULL,
    dispatched_at TIMESTAMP NULL,
    received_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_stock_transfers PRIMARY KEY (id),
    CONSTRAINT uk_transfer_number UNIQUE (transfer_number)
);

CREATE INDEX idx_transfer_status ON stock_transfers (status);
CREATE INDEX idx_transfer_src_wh ON stock_transfers (source_warehouse_id);
CREATE INDEX idx_transfer_dst_wh ON stock_transfers (destination_warehouse_id);

CREATE TABLE stock_transfer_items (
    id VARCHAR(36) NOT NULL,
    transfer_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    source_bin_id VARCHAR(36) NOT NULL,
    destination_bin_id VARCHAR(36) NOT NULL,
    requested_quantity DECIMAL(19, 4) NOT NULL,
    dispatched_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    received_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    unit_of_measure VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_stock_transfer_items PRIMARY KEY (id),
    CONSTRAINT fk_transfer_item_transfer FOREIGN KEY (transfer_id) REFERENCES stock_transfers (id)
);

CREATE INDEX idx_transfer_item_transfer ON stock_transfer_items (transfer_id);

CREATE TABLE inventory_policies (
    id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    bin_id VARCHAR(36) NULL,
    minimum_quantity DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    reorder_point DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    safety_stock DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    maximum_quantity DECIMAL(19, 4) NULL,
    low_stock_alert_active BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_inventory_policies PRIMARY KEY (id)
);

CREATE INDEX idx_policy_lookup ON inventory_policies (product_id, warehouse_id, bin_id, active);

CREATE TABLE inventory_reconciliations (
    id VARCHAR(36) NOT NULL,
    scope VARCHAR(32) NOT NULL,
    scope_id VARCHAR(36) NULL,
    status VARCHAR(32) NOT NULL,
    mismatch_count INT NOT NULL DEFAULT 0,
    details_json TEXT NULL,
    initiated_by VARCHAR(36) NULL,
    started_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP NULL,
    CONSTRAINT pk_inventory_reconciliations PRIMARY KEY (id)
);

CREATE TABLE inventory_idempotency (
    id VARCHAR(36) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response_status INT NOT NULL,
    response_payload TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_inventory_idempotency PRIMARY KEY (id),
    CONSTRAINT uk_inventory_idempotency_key_op UNIQUE (idempotency_key, operation_type)
);

CREATE TABLE inventory_outbox_events (
    event_id VARCHAR(36) NOT NULL,
    aggregate_id VARCHAR(36) NOT NULL,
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
    CONSTRAINT pk_inventory_outbox_events PRIMARY KEY (event_id)
);

CREATE INDEX idx_inv_outbox_status ON inventory_outbox_events (status, created_at);
