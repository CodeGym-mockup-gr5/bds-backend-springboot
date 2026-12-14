CREATE TABLE hoi_thoai (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    khach_hang_id       BIGINT        NOT NULL,
    bat_dong_san_id     BIGINT        NOT NULL,
    nhan_vien_id        BIGINT        NULL     COMMENT 'Nhan vien phu trach',
    tin_nhan_cuoi       VARCHAR(1000) NULL,
    tin_nhan_cuoi_luc   DATETIME      NULL,
    khach_chua_doc      INT           NOT NULL DEFAULT 0,
    noi_bo_chua_doc     INT           NOT NULL DEFAULT 0,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_hoi_thoai PRIMARY KEY (id),
    CONSTRAINT uq_hoi_thoai_khach_bds UNIQUE (khach_hang_id, bat_dong_san_id),
    CONSTRAINT fk_hoi_thoai_khach_hang FOREIGN KEY (khach_hang_id) REFERENCES khach_hang (id),
    CONSTRAINT fk_hoi_thoai_bds FOREIGN KEY (bat_dong_san_id) REFERENCES bat_dong_san (id),
    CONSTRAINT fk_hoi_thoai_nhan_vien FOREIGN KEY (nhan_vien_id) REFERENCES nhan_vien (id),
    INDEX ix_hoi_thoai_tin_nhan_cuoi_luc (tin_nhan_cuoi_luc)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE tin_nhan (
    id                      BIGINT        NOT NULL AUTO_INCREMENT,
    hoi_thoai_id            BIGINT        NOT NULL,
    nguoi_gui_tai_khoan_id  BIGINT        NOT NULL,
    la_noi_bo               BOOLEAN       NOT NULL,
    noi_dung                VARCHAR(1000) NOT NULL,
    created_at              DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_tin_nhan PRIMARY KEY (id),
    CONSTRAINT fk_tin_nhan_hoi_thoai FOREIGN KEY (hoi_thoai_id) REFERENCES hoi_thoai (id),
    CONSTRAINT fk_tin_nhan_tai_khoan FOREIGN KEY (nguoi_gui_tai_khoan_id) REFERENCES tai_khoan (id),
    INDEX ix_tin_nhan_hoi_thoai (hoi_thoai_id, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
