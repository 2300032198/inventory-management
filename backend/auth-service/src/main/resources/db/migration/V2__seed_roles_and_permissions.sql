-- Seed baseline RBAC roles and permissions (no default user credentials seeded here)

INSERT INTO roles (name, description) VALUES
    ('ROLE_ADMIN', 'Full platform administration and security management'),
    ('ROLE_WAREHOUSE_MANAGER', 'Warehouse operations, stock approvals, and reporting'),
    ('ROLE_INVENTORY_CLERK', 'Receiving shipments, stock counts, and bin movements'),
    ('ROLE_PROCUREMENT_OFFICER', 'Supplier and purchase order management'),
    ('ROLE_VIEWER', 'Read-only access to dashboards and inventory visibility');

INSERT INTO permissions (name, description) VALUES
    ('DASHBOARD_READ', 'View operational dashboard'),
    ('USERS_READ', 'View user accounts and roles'),
    ('USERS_WRITE', 'Create, update, or deactivate user accounts'),
    ('AUDIT_READ', 'View authentication and security audit logs'),
    ('PRODUCTS_READ', 'View product catalog (M2)'),
    ('PRODUCTS_WRITE', 'Manage product catalog (M2)'),
    ('INVENTORY_READ', 'View stock levels and movements (Future)'),
    ('INVENTORY_WRITE', 'Adjust or transfer stock (Future)'),
    ('PO_READ', 'View purchase orders (Future)'),
    ('PO_WRITE', 'Create and approve purchase orders (Future)');

-- ROLE_ADMIN receives all baseline permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'ROLE_ADMIN';

-- ROLE_WAREHOUSE_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('DASHBOARD_READ', 'PRODUCTS_READ', 'INVENTORY_READ', 'INVENTORY_WRITE', 'PO_READ')
WHERE r.name = 'ROLE_WAREHOUSE_MANAGER';

-- ROLE_INVENTORY_CLERK
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('DASHBOARD_READ', 'PRODUCTS_READ', 'INVENTORY_READ', 'INVENTORY_WRITE')
WHERE r.name = 'ROLE_INVENTORY_CLERK';

-- ROLE_PROCUREMENT_OFFICER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('DASHBOARD_READ', 'PRODUCTS_READ', 'INVENTORY_READ', 'PO_READ', 'PO_WRITE')
WHERE r.name = 'ROLE_PROCUREMENT_OFFICER';

-- ROLE_VIEWER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('DASHBOARD_READ', 'PRODUCTS_READ', 'INVENTORY_READ')
WHERE r.name = 'ROLE_VIEWER';
