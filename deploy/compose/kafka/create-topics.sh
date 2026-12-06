#!/usr/bin/env bash
# Creates the topics that Terraform creates in the central Kafka
# (deploy/terraform/kafka/topics.tf), with the same partitions. The broker
# does not create topics on its own, as in production.
set -euo pipefail

topics=/opt/kafka/bin/kafka-topics.sh
create() {
  "$topics" --bootstrap-server kafka:9092 --create --if-not-exists --topic "$1" --partitions "$2"
}

create helpdesk.tickets 12
create helpdesk.customers 3
create helpdesk.teams 3
create helpdesk.service-levels 3
for module in tickets teams service-levels; do
  create "helpdesk.${module}.dead-letters" 1
done
