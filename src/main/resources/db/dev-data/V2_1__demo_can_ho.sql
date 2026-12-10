SET NAMES utf8mb4;

INSERT INTO bat_dong_san (id, ma_bds, khach_hang_id, loai_bds, dia_chi, vi_tri, huong, dien_tich, gia, phap_ly, tinh_trang, ngay_dang, ghi_chu) VALUES
  (1601, 'BDS1601', 201, 'CAN_HO', 'Căn hộ 12A08 chung cư Times City, 458 Minh Khai, quận Hai Bà Trưng, Hà Nội', 'TRUNG_TAM', 'DONG_NAM', 78, 4200000000, 'Sổ hồng riêng', 'CO_SAN', '2026-12-01', '2 phòng ngủ, 2 WC, full nội thất'),
  (1602, 'BDS1602', 202, 'CAN_HO', 'Căn hộ B-1205 Vinhomes Grand Park, phường Long Thạnh Mỹ, TP. Thủ Đức, TP. Hồ Chí Minh', 'NGOAI_O', 'NAM', 69, 3100000000, 'Hợp đồng mua bán', 'CO_SAN', '2026-12-02', '2 phòng ngủ, view công viên'),
  (1603, 'BDS1603', 204, 'CAN_HO', 'Căn hộ 1508 chung cư Monarchy, đường Trần Hưng Đạo, quận Sơn Trà, Đà Nẵng', 'TRUNG_TAM', 'DONG', 72, 3600000000, 'Sổ hồng riêng', 'CO_SAN', '2026-12-03', 'View sông Hàn, gần cầu Rồng'),
  (1604, 'BDS1604', 205, 'CAN_HO', 'Căn hộ 0910 Hoàng Huy Commerce, đường Võ Nguyên Giáp, quận Lê Chân, Hải Phòng', 'TRUNG_TAM', 'BAC', 95, 3300000000, 'Sổ hồng riêng', 'CO_SAN', '2026-12-04', '3 phòng ngủ, có chỗ đỗ ô tô');

INSERT INTO hinh_anh_bds (bat_dong_san_id, duong_dan, thu_tu) VALUES
  (1601, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022093/bat-dong-san/okwlo7ukskrqdnixncjg.jpg', 1),
  (1601, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022095/bat-dong-san/tj0jxgcitc46lscja2or.jpg', 2),
  (1602, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022983/bat-dong-san/bztumcsyrnumqrzejlxm.jpg', 1),
  (1602, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022986/bat-dong-san/f4zmzndt4cu36k1dquv8.jpg', 2),
  (1603, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022103/bat-dong-san/mnskuffll50rod4nnoun.jpg', 1),
  (1603, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022105/bat-dong-san/b99huzinitzqogbgbuak.jpg', 2),
  (1604, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022542/bat-dong-san/p1csffjzijgkehpcoyzb.jpg', 1),
  (1604, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022544/bat-dong-san/pwx57p2xfcqtjegsjlj0.jpg', 2);

INSERT INTO nhu_cau (id, ma_nc, khach_hang_id, loai_bds, vi_tri, dien_tich_min, dien_tich_max, gia_min, gia_max, ghi_chu) VALUES
  (1601, 'NC1601', 203, 'CAN_HO', 'TRUNG_TAM', 65, 85, 3000000000, 4000000000, 'Căn hộ 2 phòng ngủ, gần trung tâm'),
  (1602, 'NC1602', 209, 'CAN_HO', 'NGOAI_O', 60, 75, 2800000000, 3300000000, 'Chung cư có hồ bơi');
