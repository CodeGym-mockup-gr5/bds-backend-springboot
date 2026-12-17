#!/bin/sh
# Usage: deploy/backup/restore.sh <file.sql.gz>  (khôi phục đè lên CSDL bds_broker)
set -eu

if [ $# -ne 1 ] || [ ! -f "$1" ]; then
    echo "Cách dùng: $0 <file.sql.gz>" >&2
    exit 1
fi
FILE=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
cd "$(dirname "$0")/.."

DB_ROOT_PASSWORD=$(sed -n 's/^DB_ROOT_PASSWORD=//p' .env | tail -n 1 | tr -d '\r"')
if [ -z "$DB_ROOT_PASSWORD" ]; then
    echo "Không đọc được DB_ROOT_PASSWORD trong deploy/.env" >&2
    exit 1
fi

echo "Sẽ GHI ĐÈ CSDL bds_broker bằng $FILE."
printf 'Gõ "yes" để tiếp tục: '
read -r xac_nhan
[ "$xac_nhan" = "yes" ] || { echo "Đã hủy."; exit 1; }

gunzip -c "$FILE" | docker compose exec -T -e MYSQL_PWD="$DB_ROOT_PASSWORD" mysql mysql -uroot bds_broker
echo "Khôi phục xong."
