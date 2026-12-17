ALTER TABLE thong_bao
    MODIFY nguoi_tao_id BIGINT NULL,
    ADD COLUMN loai VARCHAR(10) NOT NULL DEFAULT 'CHUNG',
    ADD COLUMN duong_dan VARCHAR(255) NULL,
    ADD CONSTRAINT ck_thong_bao_loai CHECK (loai IN ('CHUNG', 'CA_NHAN'));

CREATE TABLE goi_y_da_thong_bao (
    id              BIGINT   NOT NULL AUTO_INCREMENT,
    nhu_cau_id      BIGINT   NOT NULL,
    bat_dong_san_id BIGINT   NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_goi_y_da_thong_bao PRIMARY KEY (id),
    CONSTRAINT uq_goi_y_da_thong_bao UNIQUE (nhu_cau_id, bat_dong_san_id),
    CONSTRAINT fk_goi_y_da_thong_bao_nhu_cau FOREIGN KEY (nhu_cau_id) REFERENCES nhu_cau (id),
    CONSTRAINT fk_goi_y_da_thong_bao_bds FOREIGN KEY (bat_dong_san_id) REFERENCES bat_dong_san (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE nhat_ky_hoat_dong (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    event_id       VARCHAR(36)  NOT NULL,
    thoi_diem      DATETIME     NOT NULL,
    tai_khoan_id   BIGINT       NULL,
    ten_dang_nhap  VARCHAR(100) NULL,
    vai_tro        VARCHAR(20)  NULL,
    hanh_dong      VARCHAR(30)  NOT NULL,
    doi_tuong      VARCHAR(30)  NULL,
    doi_tuong_id   VARCHAR(50)  NULL,
    mo_ta          VARCHAR(500) NULL,
    request_id     VARCHAR(64)  NULL,
    CONSTRAINT pk_nhat_ky_hoat_dong PRIMARY KEY (id),
    CONSTRAINT uq_nhat_ky_hoat_dong_event UNIQUE (event_id),
    INDEX idx_nhat_ky_thoi_diem (thoi_diem),
    INDEX idx_nhat_ky_hanh_dong (hanh_dong)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
