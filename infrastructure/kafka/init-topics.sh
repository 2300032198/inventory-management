#!/usr/bin/env bash
set -euo pipefail

BOOTSTRAP="${KAFKA_BOOTSTRAP_SERVERS:-kafka:9092}"
REPLICATION_FACTOR="${KAFKA_REPLICATION_FACTOR:-1}"
RETENTION_MS_DEFAULT="${KAFKA_EVENT_RETENTION_MS:-604800000}"   # 7 days
RETENTION_MS_DLQ="${KAFKA_DLQ_RETENTION_MS:-2592000000}"        # 30 days
KAFKA_BIN="${KAFKA_BIN:-/opt/kafka/bin/kafka-topics.sh}"

echo "Provisioning StockFlow Kafka topics against ${BOOTSTRAP} (rf=${REPLICATION_FACTOR})..."

create_topic() {
  local topic="$1"
  local partitions="$2"
  local retention_ms="$3"

  "${KAFKA_BIN}" \
    --bootstrap-server "${BOOTSTRAP}" \
    --create \
    --if-not-exists \
    --topic "${topic}" \
    --partitions "${partitions}" \
    --replication-factor "${REPLICATION_FACTOR}" \
    --config "retention.ms=${retention_ms}" \
    --config "cleanup.policy=delete"
}

# Explicit partition design aligned with per-entity ordering & consumer concurrency
create_topic "stockflow.product.events.v1"     "${PRODUCT_TOPIC_PARTITIONS:-3}"     "${RETENTION_MS_DEFAULT}"
create_topic "stockflow.supplier.events.v1"    "${SUPPLIER_TOPIC_PARTITIONS:-3}"    "${RETENTION_MS_DEFAULT}"
create_topic "stockflow.warehouse.events.v1"   "${WAREHOUSE_TOPIC_PARTITIONS:-3}"   "${RETENTION_MS_DEFAULT}"
create_topic "stockflow.inventory.events.v1"   "${INVENTORY_TOPIC_PARTITIONS:-6}"   "${RETENTION_MS_DEFAULT}"
create_topic "stockflow.procurement.events.v1" "${PROCUREMENT_TOPIC_PARTITIONS:-3}" "${RETENTION_MS_DEFAULT}"
create_topic "stockflow.notifications.dlq"     "${DLQ_TOPIC_PARTITIONS:-3}"         "${RETENTION_MS_DLQ}"

echo "Current StockFlow topics:"
"${KAFKA_BIN}" --bootstrap-server "${BOOTSTRAP}" --describe --exclude-internal
