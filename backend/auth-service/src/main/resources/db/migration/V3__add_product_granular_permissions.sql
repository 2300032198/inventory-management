-- Add granular M2 product and category permissions without modifying V1/V2 migrations

INSERT INTO permissions (name, description) VALUES
    ('PRODUCTS_CREATE', 'Create new products in the catalog'),
    ('PRODUCTS_UPDATE', 'Update existing product details'),
    ('PRODUCTS_DELETE', 'Deactivate/soft-delete products'),
    ('CATEGORIES_MANAGE', 'Create, update, and deactivate product categories');

-- ROLE_ADMIN receives all new M2 permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('PRODUCTS_CREATE', 'PRODUCTS_UPDATE', 'PRODUCTS_DELETE', 'CATEGORIES_MANAGE')
WHERE r.name = 'ROLE_ADMIN';

-- ROLE_WAREHOUSE_MANAGER can create/update products and manage categories
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('PRODUCTS_CREATE', 'PRODUCTS_UPDATE', 'CATEGORIES_MANAGE')
WHERE r.name = 'ROLE_WAREHOUSE_MANAGER';

-- ROLE_PROCUREMENT_OFFICER can create/update products
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('PRODUCTS_CREATE', 'PRODUCTS_UPDATE')
WHERE r.name = 'ROLE_PROCUREMENT_OFFICER';
