#!/usr/bin/env bash
set -euo pipefail

# Provision logical databases for StockFlow microservices and least-privilege service users.
mysql -u root -p"${MYSQL_ROOT_PASSWORD}" <<-EOSQL
  CREATE DATABASE IF NOT EXISTS ${AUTH_DB_NAME:-stockflow_auth} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE DATABASE IF NOT EXISTS ${PRODUCT_DB_NAME:-stockflow_product} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE DATABASE IF NOT EXISTS stockflow_supplier CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE DATABASE IF NOT EXISTS stockflow_warehouse CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE DATABASE IF NOT EXISTS stockflow_inventory CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE DATABASE IF NOT EXISTS stockflow_po CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE DATABASE IF NOT EXISTS stockflow_notification CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

  CREATE USER IF NOT EXISTS '${AUTH_DB_USERNAME:-stockflow_auth_user}'@'%' IDENTIFIED BY '${AUTH_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${AUTH_DB_NAME:-stockflow_auth}.* TO '${AUTH_DB_USERNAME:-stockflow_auth_user}'@'%';

  CREATE USER IF NOT EXISTS '${PRODUCT_DB_USERNAME:-stockflow_product_user}'@'%' IDENTIFIED BY '${PRODUCT_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${PRODUCT_DB_NAME:-stockflow_product}.* TO '${PRODUCT_DB_USERNAME:-stockflow_product_user}'@'%';

  CREATE USER IF NOT EXISTS '${SUPPLIER_DB_USERNAME:-stockflow_supplier_user}'@'%' IDENTIFIED BY '${SUPPLIER_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${SUPPLIER_DB_NAME:-stockflow_supplier}.* TO '${SUPPLIER_DB_USERNAME:-stockflow_supplier_user}'@'%';

  CREATE USER IF NOT EXISTS '${WAREHOUSE_DB_USERNAME:-stockflow_warehouse_user}'@'%' IDENTIFIED BY '${WAREHOUSE_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${WAREHOUSE_DB_NAME:-stockflow_warehouse}.* TO '${WAREHOUSE_DB_USERNAME:-stockflow_warehouse_user}'@'%';

  CREATE USER IF NOT EXISTS '${INVENTORY_DB_USERNAME:-stockflow_inventory_user}'@'%' IDENTIFIED BY '${INVENTORY_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${INVENTORY_DB_NAME:-stockflow_inventory}.* TO '${INVENTORY_DB_USERNAME:-stockflow_inventory_user}'@'%';

  CREATE USER IF NOT EXISTS '${PO_DB_USERNAME:-stockflow_po_user}'@'%' IDENTIFIED BY '${PO_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${PO_DB_NAME:-stockflow_po}.* TO '${PO_DB_USERNAME:-stockflow_po_user}'@'%';

  CREATE USER IF NOT EXISTS '${NOTIFICATION_DB_USERNAME:-stockflow_notification_user}'@'%' IDENTIFIED BY '${NOTIFICATION_DB_PASSWORD}';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON ${NOTIFICATION_DB_NAME:-stockflow_notification}.* TO '${NOTIFICATION_DB_USERNAME:-stockflow_notification_user}'@'%';
  FLUSH PRIVILEGES;
EOSQL
