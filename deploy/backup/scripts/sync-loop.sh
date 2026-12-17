#!/bin/sh
# Usage: sync-loop.sh  (entrypoint của backup-sync: đẩy /backups lên Google Drive mỗi giờ)
set -u

CONF=/config/rclone/rclone.conf
DICH="${RCLONE_REMOTE:-gdrive}:${RCLONE_PATH:-realia-backups}"
CHECK_SECONDS=3600

log() { echo "$(date '+%Y-%m-%d %H:%M:%S') [backup-sync] $*"; }

if [ ! -f "$CONF" ]; then
    log "Chưa cấu hình rclone, bỏ qua đẩy lên Drive"
    exec sleep infinity
fi

while :; do
    if rclone --config "$CONF" copy /backups "$DICH" --include 'bds_broker_*.sql.gz'; then
        log "Đã đồng bộ lên $DICH"
        rclone --config "$CONF" delete --min-age 60d "$DICH" || log "Xóa bản cũ trên Drive lỗi, thử lại vòng sau"
    else
        log "Đồng bộ lên $DICH lỗi, thử lại sau $CHECK_SECONDS giây"
    fi
    sleep "$CHECK_SECONDS"
done
