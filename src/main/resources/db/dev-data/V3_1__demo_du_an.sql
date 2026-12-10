SET NAMES utf8mb4;

INSERT INTO du_an (id, ma_du_an, ten, loai_hinh, chu_dau_tu, dia_chi, vi_tri, vi_do, kinh_do, tinh_trang, nam_ban_giao, tong_dien_tich, so_block, so_tang, so_can, dien_tich_tu, dien_tich_den, mo_ta_ngan, noi_dung, noi_bat) VALUES
  (1, 'DA001', 'Khu đô thị Thanh Vân', 'KHU_DO_THI', 'Công ty CP Đầu tư Thanh Vân', 'Đường Nguyễn Văn Linh, quận Hải Châu, Đà Nẵng', 'TRUNG_TAM', 16.0596000, 108.2101000, 'DANG_MO_BAN', 2027, 12.50, NULL, NULL, 320, 60, 150,
   'Khu đô thị nhà phố liền kề giữa trung tâm Hải Châu, đầy đủ tiện ích.',
   '<h2>Tổng quan</h2><p>Khu đô thị Thanh Vân gồm nhà phố liền kề và shophouse, cách sông Hàn khoảng 1 km.</p><ul><li>Công viên nội khu 2 ha</li><li>Trường mầm non, siêu thị</li><li>An ninh 24/7</li></ul>', TRUE),
  (2, 'DA002', 'Nhà phố Hà Đông Garden', 'NHA_PHO', 'Công ty TNHH Bất động sản Minh Đức An', 'Đường Tố Hữu, quận Hà Đông, Hà Nội', 'NGOAI_O', NULL, NULL, 'DANG_MO_BAN', 2026, 3.20, NULL, 5, 96, 75, 120,
   'Dãy nhà phố 5 tầng mặt đường lớn, phù hợp vừa ở vừa kinh doanh.',
   '<h2>Vị trí</h2><p>Nằm trên trục đường Tố Hữu, kết nối nhanh vào nội thành.</p><ul><li>Mặt tiền 5 m</li><li>Sổ đỏ lâu dài</li></ul>', FALSE),
  (3, 'DA003', 'Biệt thự Đồi Thông Cẩm Lệ', 'BIET_THU', 'Công ty CP Phát triển Đô thị Hòa Phong', 'Đường Phạm Hùng, quận Cẩm Lệ, Đà Nẵng', 'NGOAI_O', 16.0152000, 108.1985000, 'DANG_MO_BAN', 2027, 8.00, NULL, 3, 64, 100, 300,
   'Quần thể biệt thự sân vườn yên tĩnh, nhiều cây xanh.',
   '<h2>Điểm nổi bật</h2><p>Mỗi căn có sân vườn riêng và gara ô tô.</p><ul><li>Hồ cảnh quan trung tâm</li><li>Câu lạc bộ thể thao</li><li>Đường nội khu rộng 13 m</li></ul>', TRUE),
  (4, 'DA004', 'Đất nền Kim Phát Quận 5', 'DAT_NEN', 'Công ty TNHH Đầu tư Kim Phát', 'Đường Võ Văn Kiệt, quận 5, TP. Hồ Chí Minh', 'TRUNG_TAM', NULL, NULL, 'DANG_MO_BAN', NULL, 1.10, NULL, NULL, 40, 50, 80,
   'Các lô đất nền đã có hạ tầng, sổ riêng từng lô.',
   '<h2>Pháp lý</h2><p>Đã có sổ riêng từng lô, xây dựng tự do theo quy hoạch.</p><ul><li>Hạ tầng điện, nước hoàn chỉnh</li><li>Đường trước lô 12 m</li></ul>', FALSE),
  (5, 'DA005', 'Chung cư Mây Hồng', 'CHUNG_CU', 'Công ty CP Xây dựng Mây Hồng', 'Đường Lạch Tray, quận Ngô Quyền, Hải Phòng', 'TRUNG_TAM', NULL, NULL, 'SAP_MO_BAN', 2028, 1.80, 2, 25, 540, 45, 110,
   'Hai tòa căn hộ 25 tầng, dự kiến mở bán quý tới.',
   '<h2>Thiết kế</h2><p>Căn hộ 1 đến 3 phòng ngủ, ban công hướng Đông Nam.</p><ul><li>Hồ bơi tầng thượng</li><li>Hầm để xe 2 tầng</li></ul>', FALSE),
  (6, 'DA006', 'Phố Cảng Hồng Bàng', 'NHA_PHO', 'Công ty CP Địa ốc Bến Cảng', 'Đường Điện Biên Phủ, quận Hồng Bàng, Hải Phòng', 'TRUNG_TAM', 20.8610000, 106.6830000, 'DA_BAN_GIAO', 2024, 2.40, NULL, 4, 80, 55, 90,
   'Dãy nhà phố đã bàn giao, cư dân đã vào ở.',
   '<h2>Hiện trạng</h2><p>Dự án đã bàn giao năm 2024, một số căn được chủ nhà rao bán lại.</p><ul><li>Gần chợ và trường học</li><li>Khu phố đã hình thành cộng đồng</li></ul>', FALSE);

INSERT INTO hinh_anh_du_an (du_an_id, duong_dan, thu_tu) VALUES
  (1, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795017704/bat-dong-san/h5sxvb4l0lfmean2wwpx.jpg', 0),
  (1, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795017704/bat-dong-san/hdblmfvfht5jtcqbsgvk.jpg', 1),
  (1, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795017704/bat-dong-san/kvuxkmc3071q4wjksh31.jpg', 2),
  (2, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795017704/bat-dong-san/sbzot3ei91rj4qoebjhc.jpg', 0),
  (2, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795017704/bat-dong-san/xfq0c7hbt4ug7iafxebw.jpg', 1),
  (3, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795017705/bat-dong-san/guclx4n6qklqkbfaetrp.jpg', 0),
  (3, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022097/bat-dong-san/tympalckm09ip81ljkxz.jpg', 1),
  (3, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022099/bat-dong-san/tnlsemjajyhrkfovsl3j.jpg', 2),
  (4, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022101/bat-dong-san/ivdl5yxnweiqgk9zhcs7.jpg', 0),
  (4, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022107/bat-dong-san/g9boseofurxfccjqerka.jpg', 1),
  (5, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022110/bat-dong-san/ittx0rwrqtv4cjqxfztj.jpg', 0),
  (5, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022545/bat-dong-san/gcoviwida5wcxhwko8ad.jpg', 1),
  (5, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022547/bat-dong-san/g3yttelyigssze4o8wi2.jpg', 2),
  (6, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022549/bat-dong-san/pzvgrs2m2kg9sjd9i7ul.jpg', 0),
  (6, 'https://res.cloudinary.com/tdo6vurq/image/upload/v1795022095/bat-dong-san/tj0jxgcitc46lscja2or.jpg', 1);

UPDATE bat_dong_san SET du_an_id = 1 WHERE id IN (308, 1501, 1504);
UPDATE bat_dong_san SET du_an_id = 2 WHERE id = 306;
UPDATE bat_dong_san SET du_an_id = 3 WHERE id = 1514;
UPDATE bat_dong_san SET du_an_id = 4 WHERE id = 309;
UPDATE bat_dong_san SET du_an_id = 6 WHERE id IN (312, 1506);
