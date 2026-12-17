#!/bin/sh
# Usage: deploy/backup/backup-now.sh  (sao lưu ngay, chạy trên máy host)
set -eu
cd "$(dirname "$0")/.."
docker compose exec db-backup sh /scripts/backup.sh
