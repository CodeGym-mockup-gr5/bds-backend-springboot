ALTER TABLE bat_dong_san DROP CHECK ck_bds_loai;
ALTER TABLE bat_dong_san ADD CONSTRAINT ck_bds_loai CHECK (loai_bds IN ('DAT', 'NHA_O', 'CAN_HO'));

ALTER TABLE nhu_cau DROP CHECK ck_nhu_cau_loai;
ALTER TABLE nhu_cau ADD CONSTRAINT ck_nhu_cau_loai CHECK (loai_bds IN ('DAT', 'NHA_O', 'CAN_HO'));
