# Database dự án Quản lý trung tâm môi giới BĐS

MySQL 8.0 chạy bằng Docker. Mọi thành viên dùng cùng cấu hình để tránh lệch môi trường.

## Yêu cầu
- Cài Docker Desktop và chờ đến khi báo "Engine running".
- Windows: Docker Desktop cần WSL 2 (trình cài đặt sẽ hướng dẫn).

## Cài đặt lần đầu
Mở Terminal (PowerShell trên Windows) trong thư mục này (thư mục có `docker-compose.yml`). Cách nhanh: mở thư mục trong File Explorer, bấm vào thanh địa chỉ, gõ `powershell` rồi Enter. Sau đó chạy:

    docker compose up -d

Lần đầu Docker tải image (khoảng 0,5–1 GB) và tạo database `bds_broker` **trống**. Chờ khoảng 30 giây rồi kiểm tra:

    docker compose ps

Cột STATUS ghi `Up ... (healthy)` là xong.

Bảng và dữ liệu do backend tạo bằng Flyway. Từ thư mục gốc repo chạy `./mvnw spring-boot:run` (hoặc `./mvnw clean test`), Flyway áp lần lượt:
1. `src/main/resources/db/migration/V1__init_schema.sql`: tạo bảng, ràng buộc, view (khớp Logical Data Model, 21 quyết định A01–A21).
2. `src/main/resources/db/dev-data/V1_1__sample_data.sql`, `V1_2__demo_hung.sql`, `V1_3__demo_hung_2.sql`, `V1_4__demo_vy.sql`: dữ liệu mẫu/demo (chỉ dùng khi phát triển).

Lịch sử áp migration nằm trong bảng `flyway_schema_history`. Môi trường không cần dữ liệu mẫu đặt biến `FLYWAY_LOCATIONS=classpath:db/migration`.

## Thông tin kết nối
| Mục | Giá trị |
|---|---|
| Host | localhost |
| Port | **3307** |
| Database | bds_broker |
| User | root |
| Password | root |
| JDBC URL | `jdbc:mysql://localhost:3307/bds_broker` |

Mật khẩu `root` chỉ dùng trên máy cá nhân khi phát triển. Không dùng cho môi trường thật.

## Kiểm tra dữ liệu

    docker exec bds-mysql mysql -uroot -proot --default-character-set=utf8mb4 bds_broker -e "SHOW TABLES; SELECT ma_bds, ngay_dang FROM bat_dong_san; SELECT ma_nv, la_admin FROM nhan_vien;"

Kết quả đúng: 12 bảng + `flyway_schema_history` + 1 view (`v_thong_ke_thang`), 3 chức vụ, 6 nhân viên. Số bất động sản phụ thuộc các file dữ liệu demo `V1_2`...`V1_4`.

## Lệnh thường dùng
| Việc cần làm | Lệnh |
|---|---|
| Tắt (giữ dữ liệu) | `docker compose stop` |
| Bật lại | `docker compose start` |
| Xóa sạch và nạp lại từ đầu | `docker compose down -v` rồi `docker compose up -d`, sau đó chạy backend |
| Xem log khi lỗi | `docker compose logs mysql` |

## Khi schema thay đổi
Từ khi dùng Flyway, không sửa file migration đã chạy (Flyway báo lỗi checksum). Đổi schema thì thêm file mới `V2__mo_ta.sql`, `V3__...` trong `db/migration`; backend tự áp khi khởi động, không cần xóa database.

Chuyển từ cách cũ (MySQL tự chạy `init/`) sang Flyway: database cũ chưa có `flyway_schema_history`, mỗi thành viên chạy **một lần** `docker compose down -v` rồi `docker compose up -d`, sau đó chạy backend.

Các lần đổi schema trước khi dùng Flyway (đã gộp vào `V1__init_schema.sql`):

Issue #78:
- `nhu_cau` thêm `gia_min`, `gia_max` (`BIGINT`, VND, cho phép NULL). Ràng buộc `ck_nhu_cau_gia`: hoặc cả hai cùng NULL, hoặc `gia_min > 0` và `gia_max >= gia_min`.
- Dữ liệu mẫu NC402–NC406, NC1501–NC1503 đã có khoảng giá; NC401 để NULL để thử trường hợp chưa có giá.

Issue #52 (Sprint 2):
- Bảng mới `chuc_vu` (`ma`, `ten`), có sẵn 3 dòng `TRUONG_PHONG`, `KE_TOAN`, `NHAN_VIEN`. `nhan_vien.chuc_vu` là khóa ngoại tới `chuc_vu.ma` (bỏ CHECK cũ).
- `nhu_cau` thêm `trang_thai` (`CHO_DUYET`, `DA_DUYET`, `TU_CHOI`, mặc định `DA_DUYET`) và `ly_do_tu_choi` (chỉ có giá trị khi `TU_CHOI`).
- Bảng mới `thong_bao_nguoi_dung`: trạng thái đã xem thông báo theo từng tài khoản.
- `thong_bao.noi_dung` đổi từ `TEXT` sang `MEDIUMTEXT`.
- `bieu_mau` thêm `ten_tep_goc`, `loai_tep` (`PDF`, `DOC`, `DOCX`, `XLS`, `XLSX`), `dung_luong`, `nguoi_tao_id` (khóa ngoại `tai_khoan`), `ngay_cap_nhat`; đều cho phép NULL.

Issue #34: bảng `khach_hang` thêm cột `trang_thai_duyet`.

Lệnh `down -v` xóa toàn bộ dữ liệu trong container. Chấp nhận được vì đây chỉ là dữ liệu mẫu.

## Lưu ý
- Port 3307 bị chiếm: sửa dòng `"3307:3306"` trong `docker-compose.yml` thành cổng khác, và đổi cả JDBC URL tương ứng.
- Lỗi `Conflict. The container name "/bds-mysql" is already in use`, `port is already allocated` hoặc `name already in use`: container cũ tên `bds-mysql` còn tồn tại (thường do từng chạy từ thư mục khác). Chạy `docker rm -f bds-mysql` rồi `docker compose up -d` lại.
- Tài khoản mẫu chưa có mật khẩu nên chưa đăng nhập được. Tài khoản Admin do backend tạo ở lần chạy đầu (đặt `nhan_vien.la_admin = TRUE`).
