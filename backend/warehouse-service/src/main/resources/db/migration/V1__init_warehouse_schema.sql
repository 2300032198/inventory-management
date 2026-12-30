-- StockFlow WarehouseService initial schema (MySQL 8.4 & H2 MySQL-mode compatible)

CREATE TABLE warehouses (
    id VARCHAR(36) NOT NULL,
    warehouse_code VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NULL,
    warehouse_type VARCHAR(40) NOT NULL,
    status VARCHAR(32) NOT NULL,
    address_line_1 VARCHAR(255) NOT NULL,
    address_line_2 VARCHAR(255) NULL,
    city VARCHAR(120) NOT NULL,
    state VARCHAR(120) NULL,
    postal_code VARCHAR(40) NULL,
    country_code VARCHAR(2) NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    contact_name VARCHAR(150) NULL,
    contact_email VARCHAR(255) NULL,
    contact_phone VARCHAR(50) NULL,
    total_capacity DECIMAL(19, 4) NULL,
    capacity_unit VARCHAR(32) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(36) NULL,
    updated_by VARCHAR(36) NULL,
    CONSTRAINT pk_warehouses PRIMARY KEY (id),
    CONSTRAINT uk_warehouses_code UNIQUE (warehouse_code)
);

CREATE INDEX idx_warehouses_status ON warehouses (status);
CREATE INDEX idx_warehouses_country ON warehouses (country_code);

CREATE TABLE zones (
    id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    zone_code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500) NULL,
    zone_type VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_zones PRIMARY KEY (id),
    CONSTRAINT uk_zones_warehouse_code UNIQUE (warehouse_id, zone_code),
    CONSTRAINT fk_zones_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id)
);

CREATE INDEX idx_zones_warehouse ON zones (warehouse_id);

CREATE TABLE aisles (
    id VARCHAR(36) NOT NULL,
    zone_id VARCHAR(36) NOT NULL,
    aisle_code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_aisles PRIMARY KEY (id),
    CONSTRAINT uk_aisles_zone_code UNIQUE (zone_id, aisle_code),
    CONSTRAINT fk_aisles_zone FOREIGN KEY (zone_id) REFERENCES zones (id)
);

CREATE INDEX idx_aisles_zone ON aisles (zone_id);

CREATE TABLE racks (
    id VARCHAR(36) NOT NULL,
    aisle_id VARCHAR(36) NOT NULL,
    rack_code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    rack_type VARCHAR(40) NULL,
    maximum_capacity DECIMAL(19, 4) NULL,
    capacity_unit VARCHAR(32) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_racks PRIMARY KEY (id),
    CONSTRAINT uk_racks_aisle_code UNIQUE (aisle_id, rack_code),
    CONSTRAINT fk_racks_aisle FOREIGN KEY (aisle_id) REFERENCES aisles (id)
);

CREATE INDEX idx_racks_aisle ON racks (aisle_id);

CREATE TABLE shelves (
    id VARCHAR(36) NOT NULL,
    rack_id VARCHAR(36) NOT NULL,
    shelf_code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    level_number INT NULL,
    maximum_capacity DECIMAL(19, 4) NULL,
    capacity_unit VARCHAR(32) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_shelves PRIMARY KEY (id),
    CONSTRAINT uk_shelves_rack_code UNIQUE (rack_id, shelf_code),
    CONSTRAINT fk_shelves_rack FOREIGN KEY (rack_id) REFERENCES racks (id)
);

CREATE INDEX idx_shelves_rack ON shelves (rack_id);

CREATE TABLE bins (
    id VARCHAR(36) NOT NULL,
    shelf_id VARCHAR(36) NOT NULL,
    warehouse_id VARCHAR(36) NOT NULL,
    bin_code VARCHAR(32) NOT NULL,
    location_path VARCHAR(200) NOT NULL,
    name VARCHAR(150) NOT NULL,
    barcode VARCHAR(64) NULL,
    bin_type VARCHAR(40) NOT NULL,
    maximum_capacity DECIMAL(19, 4) NULL,
    capacity_unit VARCHAR(32) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_bins PRIMARY KEY (id),
    CONSTRAINT uk_bins_shelf_code UNIQUE (shelf_id, bin_code),
    CONSTRAINT uk_bins_location_path UNIQUE (location_path),
    CONSTRAINT uk_bins_barcode UNIQUE (barcode),
    CONSTRAINT fk_bins_shelf FOREIGN KEY (shelf_id) REFERENCES shelves (id),
    CONSTRAINT fk_bins_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id)
);

CREATE INDEX idx_bins_shelf ON bins (shelf_id);
CREATE INDEX idx_bins_warehouse ON bins (warehouse_id);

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
    CONSTRAINT pk_warehouse_outbox_events PRIMARY KEY (id)
);

CREATE INDEX idx_warehouse_outbox_status_created ON outbox_events (status, created_at);
