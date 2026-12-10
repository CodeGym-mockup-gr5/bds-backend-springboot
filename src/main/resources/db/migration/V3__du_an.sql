CREATE TABLE du_an (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    ma_du_an        VARCHAR(20)   NULL     COMMENT 'DA<id>, toi thieu 3 chu so (A01)',
    ten             VARCHAR(150)  NOT NULL,
    loai_hinh       VARCHAR(20)   NOT NULL,
    chu_dau_tu      VARCHAR(150)  NULL,
    dia_chi         VARCHAR(255)  NOT NULL,
    vi_tri          VARCHAR(10)   NOT NULL,
    vi_do           DECIMAL(10,7) NULL     COMMENT 'Vi do (Latitude, -90..90)',
    kinh_do         DECIMAL(10,7) NULL     COMMENT 'Kinh do (Longitude, -180..180)',
    tinh_trang      VARCHAR(20)   NOT NULL,
    nam_ban_giao    SMALLINT      NULL,
    tong_dien_tich  DECIMAL(10,2) NULL     COMMENT 'ha',
    so_block        INT           NULL,
    so_tang         INT           NULL,
    so_can          INT           NULL,
    dien_tich_tu    DECIMAL(10,2) NULL     COMMENT 'm2 moi can',
    dien_tich_den   DECIMAL(10,2) NULL     COMMENT 'm2 moi can',
    mo_ta_ngan      VARCHAR(300)  NULL,
    noi_dung        MEDIUMTEXT    NULL,
    noi_bat         BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at      DATETIME      NULL,
    CONSTRAINT pk_du_an PRIMARY KEY (id),
    CONSTRAINT uq_du_an_ma UNIQUE (ma_du_an),
    CONSTRAINT ck_du_an_loai_hinh CHECK (loai_hinh IN ('CHUNG_CU', 'KHU_DO_THI', 'DAT_NEN', 'NHA_PHO', 'BIET_THU')),
    CONSTRAINT ck_du_an_vi_tri CHECK (vi_tri IN ('TRUNG_TAM', 'NGOAI_O')),
    CONSTRAINT ck_du_an_tinh_trang CHECK (tinh_trang IN ('SAP_MO_BAN', 'DANG_MO_BAN', 'DA_BAN_GIAO')),
    CONSTRAINT ck_du_an_vi_do CHECK (vi_do IS NULL OR (vi_do >= -90 AND vi_do <= 90)),
    CONSTRAINT ck_du_an_kinh_do CHECK (kinh_do IS NULL OR (kinh_do >= -180 AND kinh_do <= 180)),
    CONSTRAINT ck_du_an_nam_ban_giao CHECK (nam_ban_giao IS NULL OR (nam_ban_giao >= 1900 AND nam_ban_giao <= 2100)),
    CONSTRAINT ck_du_an_tong_dien_tich CHECK (tong_dien_tich IS NULL OR tong_dien_tich > 0),
    CONSTRAINT ck_du_an_so_block CHECK (so_block IS NULL OR so_block > 0),
    CONSTRAINT ck_du_an_so_tang CHECK (so_tang IS NULL OR so_tang > 0),
    CONSTRAINT ck_du_an_so_can CHECK (so_can IS NULL OR so_can > 0),
    CONSTRAINT ck_du_an_dien_tich_tu CHECK (dien_tich_tu IS NULL OR dien_tich_tu > 0),
    CONSTRAINT ck_du_an_dien_tich_den CHECK (dien_tich_den IS NULL OR dien_tich_den > 0),
    CONSTRAINT ck_du_an_khoang_dien_tich CHECK (dien_tich_tu IS NULL OR dien_tich_den IS NULL
                                                 OR dien_tich_den >= dien_tich_tu)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE hinh_anh_du_an (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    du_an_id        BIGINT       NOT NULL,
    duong_dan       VARCHAR(500) NOT NULL,
    thu_tu          INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_hinh_anh_du_an PRIMARY KEY (id),
    CONSTRAINT fk_hinh_anh_du_an FOREIGN KEY (du_an_id) REFERENCES du_an (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

ALTER TABLE bat_dong_san ADD COLUMN du_an_id BIGINT NULL AFTER khach_hang_id;
CREATE INDEX ix_bds_du_an ON bat_dong_san (du_an_id, tinh_trang);
ALTER TABLE bat_dong_san ADD CONSTRAINT fk_bds_du_an FOREIGN KEY (du_an_id) REFERENCES du_an (id);
