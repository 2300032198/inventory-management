-- Add granular M5 procurement and notification permissions without modifying V1-V5 migrations

INSERT INTO permissions (name, description) VALUES
    ('PROCUREMENT_REQUISITION_VIEW', 'View purchase requisitions'),
    ('PROCUREMENT_REQUISITION_CREATE', 'Create and edit draft purchase requisitions'),
    ('PROCUREMENT_REQUISITION_SUBMIT', 'Submit and cancel purchase requisitions'),
    ('PROCUREMENT_PO_VIEW', 'View purchase orders and approval history'),
    ('PROCUREMENT_PO_CREATE', 'Create purchase orders'),
    ('PROCUREMENT_PO_UPDATE', 'Update draft purchase orders and submit for approval'),
    ('PROCUREMENT_PO_APPROVE', 'Approve purchase orders'),
    ('PROCUREMENT_PO_REJECT', 'Reject or request changes on purchase orders'),
    ('PROCUREMENT_PO_CANCEL', 'Cancel or close eligible purchase orders'),
    ('PROCUREMENT_GRN_VIEW', 'View goods receiving notes and receipt status'),
    ('PROCUREMENT_GRN_CREATE', 'Create and submit goods receiving notes'),
    ('PROCUREMENT_GRN_ACCEPT', 'Inspect and accept GRN deliveries to trigger inventory receipt'),
    ('PROCUREMENT_GRN_REJECT', 'Reject GRN deliveries'),
    ('PROCUREMENT_REPORT_VIEW', 'View procurement analytics and summary reports'),
    ('NOTIFICATION_VIEW', 'View personal notifications and unread count'),
    ('NOTIFICATION_MARK_READ', 'Mark personal notifications as read'),
    ('NOTIFICATION_MANAGE_PREFERENCES', 'Manage personal notification preferences');

-- ROLE_ADMIN receives all M5 permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'PROCUREMENT_REQUISITION_VIEW', 'PROCUREMENT_REQUISITION_CREATE', 'PROCUREMENT_REQUISITION_SUBMIT',
      'PROCUREMENT_PO_VIEW', 'PROCUREMENT_PO_CREATE', 'PROCUREMENT_PO_UPDATE',
      'PROCUREMENT_PO_APPROVE', 'PROCUREMENT_PO_REJECT', 'PROCUREMENT_PO_CANCEL',
      'PROCUREMENT_GRN_VIEW', 'PROCUREMENT_GRN_CREATE', 'PROCUREMENT_GRN_ACCEPT', 'PROCUREMENT_GRN_REJECT',
      'PROCUREMENT_REPORT_VIEW',
      'NOTIFICATION_VIEW', 'NOTIFICATION_MARK_READ', 'NOTIFICATION_MANAGE_PREFERENCES'
  )
WHERE r.name = 'ROLE_ADMIN';

-- ROLE_PROCUREMENT_OFFICER manages requisitions, POs, and views reports/GRNs
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'PROCUREMENT_REQUISITION_VIEW', 'PROCUREMENT_REQUISITION_CREATE', 'PROCUREMENT_REQUISITION_SUBMIT',
      'PROCUREMENT_PO_VIEW', 'PROCUREMENT_PO_CREATE', 'PROCUREMENT_PO_UPDATE', 'PROCUREMENT_PO_CANCEL',
      'PROCUREMENT_GRN_VIEW', 'PROCUREMENT_REPORT_VIEW',
      'NOTIFICATION_VIEW', 'NOTIFICATION_MARK_READ', 'NOTIFICATION_MANAGE_PREFERENCES'
  )
WHERE r.name = 'ROLE_PROCUREMENT_OFFICER';

-- ROLE_WAREHOUSE_MANAGER approves POs (when permitted by threshold), handles GRN receiving, views reports
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'PROCUREMENT_REQUISITION_VIEW', 'PROCUREMENT_PO_VIEW',
      'PROCUREMENT_PO_APPROVE', 'PROCUREMENT_PO_REJECT',
      'PROCUREMENT_GRN_VIEW', 'PROCUREMENT_GRN_CREATE', 'PROCUREMENT_GRN_ACCEPT', 'PROCUREMENT_GRN_REJECT',
      'PROCUREMENT_REPORT_VIEW',
      'NOTIFICATION_VIEW', 'NOTIFICATION_MARK_READ', 'NOTIFICATION_MANAGE_PREFERENCES'
  )
WHERE r.name = 'ROLE_WAREHOUSE_MANAGER';

-- ROLE_INVENTORY_CLERK creates and views GRNs
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'PROCUREMENT_PO_VIEW', 'PROCUREMENT_GRN_VIEW', 'PROCUREMENT_GRN_CREATE',
      'NOTIFICATION_VIEW', 'NOTIFICATION_MARK_READ', 'NOTIFICATION_MANAGE_PREFERENCES'
  )
WHERE r.name = 'ROLE_INVENTORY_CLERK';

-- ROLE_VIEWER is read-only + personal notification access
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.name IN (
      'PROCUREMENT_REQUISITION_VIEW', 'PROCUREMENT_PO_VIEW', 'PROCUREMENT_GRN_VIEW', 'PROCUREMENT_REPORT_VIEW',
      'NOTIFICATION_VIEW', 'NOTIFICATION_MARK_READ', 'NOTIFICATION_MANAGE_PREFERENCES'
  )
WHERE r.name = 'ROLE_VIEWER';
