#!/bin/sh
# Usage: backup.sh  (chạy trong container db-backup, cần MYSQL_PWD)
set -u

BACKUP_DIR=${BACKUP_DIR:-/backups}
BACKUP_KEEP=${BACKUP_KEEP:-8}
DB_NAME=bds_broker

log() { echo "$(date '+%Y-%m-%d %H:%M:%S') [backup] $*"; }

dich="$BACKUP_DIR/${DB_NAME}_$(date '+%Y%m%d_%H%M').sql.gz"
tho="$dich.sql.tmp"
nen="$dich.tmp"
trap 'rm -f "$tho" "$nen"' EXIT

log "Bắt đầu sao lưu $DB_NAME"
if ! mysqldump -h mysql -uroot --single-transaction --routines --triggers --events \
        --set-gtid-purged=OFF "$DB_NAME" >"$tho"; then
    log "Sao lưu thất bại: mysqldump lỗi"
    exit 1
fi
if ! gzip -c "$tho" >"$nen" || ! mv "$nen" "$dich"; then
    log "Sao lưu thất bại: không nén hoặc ghi được file"
    exit 1
fi
log "Đã tạo $dich ($(wc -c <"$dich") byte)"

ls -1t "$BACKUP_DIR"/"$DB_NAME"_*.sql.gz | tail -n +"$((BACKUP_KEEP + 1))" | while read -r cu; do
    rm -f "$cu"
    log "Đã xóa bản cũ $cu"
done
