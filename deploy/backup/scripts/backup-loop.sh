#!/bin/sh
# Usage: backup-loop.sh  (entrypoint của db-backup: sao lưu bù lịch, kiểm tra mỗi giờ)
set -u

BACKUP_DIR=${BACKUP_DIR:-/backups}
BACKUP_INTERVAL_DAYS=${BACKUP_INTERVAL_DAYS:-7}
BACKUP_KEEP=${BACKUP_KEEP:-8}
CHECK_SECONDS=3600
export BACKUP_DIR BACKUP_KEEP

log() { echo "$(date '+%Y-%m-%d %H:%M:%S') [backup-loop] $*"; }

can_sao_luu() {
    moi_nhat=$(ls -1t "$BACKUP_DIR"/bds_broker_*.sql.gz 2>/dev/null | head -n 1)
    [ -z "$moi_nhat" ] && return 0
    [ -n "$(find "$moi_nhat" -mmin +$((BACKUP_INTERVAL_DAYS * 1440)))" ]
}

log "Khởi động: chu kỳ $BACKUP_INTERVAL_DAYS ngày, giữ $BACKUP_KEEP bản"
while :; do
    if can_sao_luu; then
        sh /scripts/backup.sh || log "Lần sao lưu này lỗi, thử lại sau $CHECK_SECONDS giây"
    fi
    sleep "$CHECK_SECONDS"
done
