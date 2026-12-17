# Triển khai bằng Docker Compose

Chạy trong thư mục `deploy/`: `docker compose up -d`. Biến bí mật đặt trong `deploy/.env` (xem `.env.example`).

## Múi giờ

Toàn bộ hệ thống chạy giờ Việt Nam (UTC+7):

- MySQL: `--default-time-zone=+07:00` (dùng offset vì Việt Nam không có giờ mùa hè, không cần nạp bảng tz). `NOW()` và `DEFAULT CURRENT_TIMESTAMP` ra giờ VN.
- Backend: image đặt `TZ=Asia/Ho_Chi_Minh` và `-Duser.timezone=Asia/Ho_Chi_Minh`; compose đặt thêm `TZ`. JDBC dùng `serverTimezone=Asia/Ho_Chi_Minh`.
- Frontend, các container sao lưu: `TZ=Asia/Ho_Chi_Minh`.
- CI: job `build-test` đặt `TZ=Asia/Ho_Chi_Minh` cho cả runner và service MySQL.

Kiểm tra nhanh: `docker compose exec mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SELECT NOW(), @@global.time_zone"'`.

## Kafka

Backend dùng Kafka cho hai luồng bất đồng bộ: báo khách khi có BĐS mới phù hợp nhu cầu (topic `realia.bds-moi`) và nhật ký hoạt động (topic `realia.nhat-ky`). Mỗi topic 3 partition; sự kiện xử lý lỗi sau 3 lần thử lại được chuyển sang topic `<tên>.DLT`.

- Service `kafka` (image `apache/kafka:3.9.0`) chạy KRaft một node (broker + controller), heap `-Xmx512m -Xms256m`, dữ liệu trong volume `bds-kafka-data`. Listener nội bộ `kafka:9092`, không mở cổng ra host.
- `backend` chờ `kafka` healthy rồi mới chạy, kết nối qua `KAFKA_BOOTSTRAP_SERVERS=kafka:9092`. Topic được backend tự tạo khi khởi động.
- Kafka không chạy thì nghiệp vụ vẫn hoạt động, chỉ mất thông báo gợi ý và nhật ký của khoảng thời gian đó (backend ghi log ERROR).
- `KAFKA_ENABLED=false` tắt hẳn Kafka: không gửi sự kiện, không chạy listener, không tự tạo topic. Chạy dev chỉ với MySQL (`./mvnw spring-boot:run`, không có Kafka) thì đặt biến này để không bị log lỗi kết nối liên tục, ví dụ `KAFKA_ENABLED=false ./mvnw spring-boot:run`. Khi đó không có thông báo gợi ý BĐS và không ghi nhật ký hoạt động.
- Giao diện xem topic (không chạy mặc định): `docker compose --profile tools up -d kafka-ui`, mở `http://localhost:8090` trên máy chủ. Tắt: `docker compose stop kafka-ui`.
- Xem nhanh bằng dòng lệnh: `docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list`.

## Sao lưu và khôi phục

**Cơ chế bù lịch.** Máy không bật 24/7 nên không dùng cron cố định. Service `db-backup` kiểm tra lúc khởi động và sau đó mỗi giờ: nếu chưa có bản sao lưu nào hoặc bản mới nhất cũ hơn `BACKUP_INTERVAL_DAYS` ngày (mặc định 7) thì sao lưu ngay. Bật máy sau nhiều ngày nghỉ sẽ có bản sao lưu trong vài phút.

**Nơi lưu.** `deploy/backups/bds_broker_YYYYMMDD_HHMM.sql.gz` trên máy host. Giữ `BACKUP_KEEP` bản mới nhất (mặc định 8, tức khoảng 2 tháng). Hai biến này đặt được trong `deploy/.env`. Thư mục `deploy/backups/` không được commit.

Xem log: `docker compose logs -f db-backup`.

**Sao lưu ngay** (ví dụ trước khi deploy bản mới):

```sh
deploy/backup/backup-now.sh
```

**Khôi phục** (ghi đè toàn bộ CSDL `bds_broker`, phải gõ `yes` để xác nhận):

```sh
deploy/backup/restore.sh deploy/backups/bds_broker_20261217_0930.sql.gz
```

Mật khẩu root đọc từ `deploy/.env`, không in ra màn hình. Nên dừng backend trong lúc khôi phục: `docker compose stop backend`, khôi phục xong thì `docker compose start backend`.

**Thử khôi phục** (nên làm định kỳ, không đụng CSDL thật):

```sh
docker run -d --name thu-khoi-phuc -e MYSQL_ROOT_PASSWORD=thu -e MYSQL_DATABASE=bds_broker mysql:8.0
# đợi khoảng 30 giây cho MySQL khởi động
gunzip -c deploy/backups/<file>.sql.gz | docker exec -i thu-khoi-phuc mysql -uroot -pthu bds_broker
docker exec thu-khoi-phuc mysql -uroot -pthu bds_broker -e "SELECT COUNT(*) FROM bat_dong_san"
docker rm -f thu-khoi-phuc
```

## Đẩy bản sao lưu lên Google Drive

Service `backup-sync` mỗi giờ chép `deploy/backups/` lên Drive bằng rclone, rồi xóa trên Drive các bản cũ hơn 60 ngày. Chưa có cấu hình thì service chỉ ghi log "Chưa cấu hình rclone, bỏ qua đẩy lên Drive" và đứng chờ. Mất mạng thì thử lại ở vòng sau.

Cấu hình một lần trong WSL:

1. Cài rclone: `sudo -v ; curl https://rclone.org/install.sh | sudo bash`
2. Tạo remote: `rclone config` → `n` (new remote) → tên `gdrive` → kiểu `drive` → để trống client id/secret → scope chọn `drive.file` (rclone chỉ thấy file do chính nó tạo) → đăng nhập Google qua trình duyệt khi được hỏi.
3. Chép cấu hình vào thư mục compose đọc:
   ```sh
   cp ~/.config/rclone/rclone.conf deploy/backup/rclone/rclone.conf
   docker compose restart backup-sync
   ```
4. Kiểm tra: `docker compose logs -f backup-sync`, sau đó xem thư mục `realia-backups` trên Drive.

`rclone.conf` chứa token truy cập Drive: **không commit** (đã có trong `.gitignore`). Đổi tên remote hoặc thư mục đích bằng `RCLONE_REMOTE`, `RCLONE_PATH` trong `deploy/.env`.
