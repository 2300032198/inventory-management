-- Add granular M3 supplier and warehouse/location permissions without modifying V1/V2/V3 migrations

INSERT INTO permissions (name, description) VALUES
    ('SUPPLIERS_VIEW', 'View supplier profiles, contacts, addresses, and linked products'),
    ('SUPPLIERS_CREATE', 'Create new supplier records'),
    ('SUPPLIERS_UPDATE', 'Update supplier details'),
    ('SUPPLIERS_DELETE', 'Deactivate supplier records'),
    ('SUPPLIERS_MANAGE_STATUS', 'Change supplier lifecycle status (activate, suspend, review)'),
    ('SUPPLIERS_MANAGE_CONTACTS', 'Create, update, and deactivate supplier contacts and addresses'),
    ('SUPPLIERS_MANAGE_PRODUCTS', 'Link, update, and set preferred supplier-product mappings'),
    ('WAREHOUSES_VIEW', 'View warehouse sites and capacity metadata'),
    ('WAREHOUSES_CREATE', 'Create new warehouse sites'),
    ('WAREHOUSES_UPDATE', 'Update warehouse metadata and capacity configuration'),
    ('WAREHOUSES_DELETE', 'Deactivate warehouse sites'),
    ('WAREHOUSES_MANAGE_STATUS', 'Change warehouse lifecycle status'),
    ('LOCATIONS_VIEW', 'View warehouse location hierarchy (zones, aisles, racks, shelves, bins)'),
    ('LOCATIONS_CREATE', 'Create storage locations within a warehouse'),
    ('LOCATIONS_UPDATE', 'Update storage locations and metadata'),
    ('LOCATIONS_DELETE', 'Deactivate storage locations');

-- ROLE_ADMIN receives all M3 permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'SUPPLIERS_VIEW', 'SUPPLIERS_CREATE', 'SUPPLIERS_UPDATE', 'SUPPLIERS_DELETE',
      'SUPPLIERS_MANAGE_STATUS', 'SUPPLIERS_MANAGE_CONTACTS', 'SUPPLIERS_MANAGE_PRODUCTS',
      'WAREHOUSES_VIEW', 'WAREHOUSES_CREATE', 'WAREHOUSES_UPDATE', 'WAREHOUSES_DELETE',
      'WAREHOUSES_MANAGE_STATUS', 'LOCATIONS_VIEW', 'LOCATIONS_CREATE', 'LOCATIONS_UPDATE', 'LOCATIONS_DELETE'
  )
WHERE r.name = 'ROLE_ADMIN';

-- ROLE_PROCUREMENT_OFFICER manages suppliers
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'SUPPLIERS_VIEW', 'SUPPLIERS_CREATE', 'SUPPLIERS_UPDATE',
      'SUPPLIERS_MANAGE_CONTACTS', 'SUPPLIERS_MANAGE_PRODUCTS',
      'WAREHOUSES_VIEW', 'LOCATIONS_VIEW'
  )
WHERE r.name = 'ROLE_PROCUREMENT_OFFICER';

-- ROLE_WAREHOUSE_MANAGER manages warehouses & locations, views suppliers
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'SUPPLIERS_VIEW',
      'WAREHOUSES_VIEW', 'WAREHOUSES_CREATE', 'WAREHOUSES_UPDATE', 'WAREHOUSES_MANAGE_STATUS',
      'LOCATIONS_VIEW', 'LOCATIONS_CREATE', 'LOCATIONS_UPDATE', 'LOCATIONS_DELETE'
  )
WHERE r.name = 'ROLE_WAREHOUSE_MANAGER';

-- ROLE_INVENTORY_CLERK views suppliers, warehouses, and locations
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('SUPPLIERS_VIEW', 'WAREHOUSES_VIEW', 'LOCATIONS_VIEW')
WHERE r.name = 'ROLE_INVENTORY_CLERK';

-- ROLE_VIEWER has read-only access
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('SUPPLIERS_VIEW', 'WAREHOUSES_VIEW', 'LOCATIONS_VIEW')
WHERE r.name = 'ROLE_VIEWER';
