-- StockFlow SupplierService initial schema (MySQL 8.4 & H2 MySQL-mode compatible)

CREATE TABLE suppliers (
    id VARCHAR(36) NOT NULL,
    supplier_code VARCHAR(64) NOT NULL,
    legal_name VARCHAR(200) NOT NULL,
    display_name VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(50) NULL,
    website VARCHAR(300) NULL,
    tax_identifier VARCHAR(100) NULL,
    registration_identifier VARCHAR(100) NULL,
    payment_terms VARCHAR(100) NULL,
    currency VARCHAR(3) NOT NULL,
    lead_time_days INT NULL,
    status VARCHAR(32) NOT NULL,
    notes VARCHAR(2000) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(36) NULL,
    updated_by VARCHAR(36) NULL,
    CONSTRAINT pk_suppliers PRIMARY KEY (id),
    CONSTRAINT uk_suppliers_code UNIQUE (supplier_code),
    CONSTRAINT uk_suppliers_reg_id UNIQUE (registration_identifier)
);

CREATE INDEX idx_suppliers_status ON suppliers (status);
CREATE INDEX idx_suppliers_display_name ON suppliers (display_name);

CREATE TABLE supplier_addresses (
    id VARCHAR(36) NOT NULL,
    supplier_id VARCHAR(36) NOT NULL,
    address_type VARCHAR(32) NOT NULL,
    address_line_1 VARCHAR(255) NOT NULL,
    address_line_2 VARCHAR(255) NULL,
    city VARCHAR(120) NOT NULL,
    state VARCHAR(120) NULL,
    postal_code VARCHAR(40) NULL,
    country_code VARCHAR(2) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_supplier_addresses PRIMARY KEY (id),
    CONSTRAINT fk_supplier_addresses_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id)
);

CREATE INDEX idx_supplier_addresses_supplier ON supplier_addresses (supplier_id);
CREATE INDEX idx_supplier_addresses_country ON supplier_addresses (country_code);

CREATE TABLE supplier_contacts (
    id VARCHAR(36) NOT NULL,
    supplier_id VARCHAR(36) NOT NULL,
    name VARCHAR(150) NOT NULL,
    designation VARCHAR(120) NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(50) NULL,
    primary_contact BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_supplier_contacts PRIMARY KEY (id),
    CONSTRAINT fk_supplier_contacts_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id)
);

CREATE INDEX idx_supplier_contacts_supplier ON supplier_contacts (supplier_id);

CREATE TABLE supplier_products (
    id VARCHAR(36) NOT NULL,
    supplier_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    supplier_sku VARCHAR(64) NULL,
    supplier_product_name VARCHAR(200) NULL,
    unit_price DECIMAL(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    minimum_order_quantity INT NOT NULL DEFAULT 1,
    lead_time_days INT NULL,
    preferred_supplier BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_supplier_products PRIMARY KEY (id),
    CONSTRAINT uk_supplier_product_pair UNIQUE (supplier_id, product_id),
    CONSTRAINT fk_supplier_products_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id)
);

CREATE INDEX idx_supplier_products_product ON supplier_products (product_id);
CREATE INDEX idx_supplier_products_preferred ON supplier_products (product_id, preferred_supplier);

CREATE TABLE outbox_events (
    id VARCHAR(36) NOT NULL,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    event_version INT NOT NULL DEFAULT 1,
    topic VARCHAR(128) NOT NULL,
    event_key VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    correlation_id VARCHAR(64) NULL,
    actor_id VARCHAR(36) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    CONSTRAINT pk_supplier_outbox_events PRIMARY KEY (id)
);

CREATE INDEX idx_supplier_outbox_status_created ON outbox_events (status, created_at);
