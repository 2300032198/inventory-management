-- StockFlow ProductService initial schema (MySQL 8.4 & H2 MySQL-mode compatible)

CREATE TABLE categories (
    id VARCHAR(36) NOT NULL,
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL,
    description VARCHAR(500) NULL,
    parent_category_id VARCHAR(36) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT uk_categories_slug UNIQUE (slug),
    CONSTRAINT fk_categories_parent FOREIGN KEY (parent_category_id) REFERENCES categories (id)
);

CREATE INDEX idx_categories_parent ON categories (parent_category_id);
CREATE INDEX idx_categories_active ON categories (active);

CREATE TABLE products (
    id VARCHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NULL,
    sku VARCHAR(64) NOT NULL,
    barcode VARCHAR(64) NULL,
    category_id VARCHAR(36) NOT NULL,
    brand VARCHAR(120) NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    product_type VARCHAR(32) NOT NULL,
    image_storage_key VARCHAR(255) NULL,
    image_url VARCHAR(500) NULL,
    image_content_type VARCHAR(100) NULL,
    image_file_name VARCHAR(255) NULL,
    image_size_bytes BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(36) NULL,
    updated_by VARCHAR(36) NULL,
    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT uk_products_barcode UNIQUE (barcode),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id)
);

CREATE INDEX idx_products_category ON products (category_id);
CREATE INDEX idx_products_active ON products (active);
CREATE INDEX idx_products_brand ON products (brand);
CREATE INDEX idx_products_name ON products (name);

-- Transactional Outbox for reliable Kafka lifecycle event publishing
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
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    CONSTRAINT pk_outbox_events PRIMARY KEY (id)
);

CREATE INDEX idx_outbox_status_created ON outbox_events (status, created_at);
