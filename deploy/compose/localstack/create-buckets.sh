#!/usr/bin/env bash
# Runs when LocalStack is ready: the bucket the storage team creates in production.
set -euo pipefail
awslocal s3 mb s3://helpdesk-tickets-attachments
