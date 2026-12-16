#!/bin/sh
set -eu
for topic in lms.batch.item-requested.v1 lms.batch.item-outcome.v1 lms.audit.operation.v1 lms.batch.item-requested.v1.dlt lms.batch.item-outcome.v1.dlt lms.audit.operation.v1.dlt; do
    /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --create --if-not-exists --topic "$topic" --partitions 3 --replication-factor 1
done
