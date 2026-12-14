SET NAMES utf8mb4;

DELETE FROM hinh_anh_du_an WHERE du_an_id IN (1, 2, 3, 4, 5, 6);

INSERT INTO hinh_anh_du_an (du_an_id, duong_dan, thu_tu) VALUES
  (1, 'https://images.unsplash.com/photo-1506092309076-af15fb0051e3?auto=format&fit=crop&w=1600&q=80', 0),
  (1, 'https://images.unsplash.com/photo-1516156008625-3a9d6067fab5?auto=format&fit=crop&w=1600&q=80', 1),
  (2, 'https://images.unsplash.com/photo-1715292453999-14cfb3d0b06a?auto=format&fit=crop&w=1600&q=80', 0),
  (2, 'https://images.unsplash.com/photo-1667971283888-10181851e4c6?auto=format&fit=crop&w=1600&q=80', 1),
  (3, 'https://images.unsplash.com/photo-1706808849777-96e0d7be3bb7?auto=format&fit=crop&w=1600&q=80', 0),
  (3, 'https://images.unsplash.com/photo-1721222204126-e7042f2893b1?auto=format&fit=crop&w=1600&q=80', 1),
  (4, 'https://images.unsplash.com/photo-1725144690031-8cc8b3fe0725?auto=format&fit=crop&w=1600&q=80', 0),
  (4, 'https://images.unsplash.com/photo-1654128449918-e8d602f65c9b?auto=format&fit=crop&w=1600&q=80', 1),
  (5, 'https://images.unsplash.com/photo-1759882611054-fa61e7fa3099?auto=format&fit=crop&w=1600&q=80', 0),
  (5, 'https://images.unsplash.com/photo-1491315893496-ba88c5f640c3?auto=format&fit=crop&w=1600&q=80', 1),
  (5, 'https://images.unsplash.com/photo-1665389578998-a6de90729cc5?auto=format&fit=crop&w=1600&q=80', 2),
  (6, 'https://images.unsplash.com/photo-1667971283888-10181851e4c6?auto=format&fit=crop&w=1600&q=80', 0),
  (6, 'https://images.unsplash.com/photo-1715292453999-14cfb3d0b06a?auto=format&fit=crop&w=1600&q=80', 1);

UPDATE bat_dong_san SET dien_tich = 250, gia = 12500000000 WHERE id = 1514;
