-- Add granular InventoryEngine permissions without modifying V1-V4 migrations

INSERT INTO permissions (name, description) VALUES
    ('INVENTORY_VIEW', 'View stock balances, ledger history, policies, and dashboard metrics'),
    ('INVENTORY_RECEIVE', 'Post opening balances and stock receipts into bins'),
    ('INVENTORY_ISSUE', 'Issue available stock from bins'),
    ('INVENTORY_ADJUST', 'Post authorized stock increase/decrease adjustments'),
    ('INVENTORY_RESERVE', 'Create stock reservations'),
    ('INVENTORY_RELEASE', 'Release or cancel active reservations'),
    ('INVENTORY_CONSUME', 'Consume reserved stock'),
    ('INVENTORY_TRANSFER_VIEW', 'View stock transfers and in-transit items'),
    ('INVENTORY_TRANSFER_CREATE', 'Create and request stock transfers'),
    ('INVENTORY_TRANSFER_APPROVE', 'Approve or reject stock transfer requests'),
    ('INVENTORY_TRANSFER_DISPATCH', 'Dispatch approved stock transfers'),
    ('INVENTORY_TRANSFER_RECEIVE', 'Receive dispatched stock transfers (partial or full)'),
    ('INVENTORY_RECONCILE', 'Execute inventory reconciliation audits and manage policies');

-- ROLE_ADMIN receives all inventory permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'INVENTORY_VIEW', 'INVENTORY_RECEIVE', 'INVENTORY_ISSUE', 'INVENTORY_ADJUST',
      'INVENTORY_RESERVE', 'INVENTORY_RELEASE', 'INVENTORY_CONSUME',
      'INVENTORY_TRANSFER_VIEW', 'INVENTORY_TRANSFER_CREATE', 'INVENTORY_TRANSFER_APPROVE',
      'INVENTORY_TRANSFER_DISPATCH', 'INVENTORY_TRANSFER_RECEIVE', 'INVENTORY_RECONCILE'
  )
WHERE r.name = 'ROLE_ADMIN';

-- ROLE_WAREHOUSE_MANAGER handles full warehouse inventory lifecycle including approvals & reconciliation
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'INVENTORY_VIEW', 'INVENTORY_RECEIVE', 'INVENTORY_ISSUE', 'INVENTORY_ADJUST',
      'INVENTORY_RESERVE', 'INVENTORY_RELEASE', 'INVENTORY_CONSUME',
      'INVENTORY_TRANSFER_VIEW', 'INVENTORY_TRANSFER_CREATE', 'INVENTORY_TRANSFER_APPROVE',
      'INVENTORY_TRANSFER_DISPATCH', 'INVENTORY_TRANSFER_RECEIVE', 'INVENTORY_RECONCILE'
  )
WHERE r.name = 'ROLE_WAREHOUSE_MANAGER';

-- ROLE_INVENTORY_CLERK executes operational receiving, issuing, reserving, and transfer execution
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'INVENTORY_VIEW', 'INVENTORY_RECEIVE', 'INVENTORY_ISSUE',
      'INVENTORY_RESERVE', 'INVENTORY_RELEASE', 'INVENTORY_CONSUME',
      'INVENTORY_TRANSFER_VIEW', 'INVENTORY_TRANSFER_CREATE',
      'INVENTORY_TRANSFER_DISPATCH', 'INVENTORY_TRANSFER_RECEIVE'
  )
WHERE r.name = 'ROLE_INVENTORY_CLERK';

-- ROLE_PROCUREMENT_OFFICER has visibility plus reservation/release for procurement planning
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('INVENTORY_VIEW', 'INVENTORY_TRANSFER_VIEW')
WHERE r.name = 'ROLE_PROCUREMENT_OFFICER';

-- ROLE_VIEWER is strictly read-only
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN ('INVENTORY_VIEW', 'INVENTORY_TRANSFER_VIEW')
WHERE r.name = 'ROLE_VIEWER';
