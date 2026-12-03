package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;

public record DuLieuBdsChamDiem(ViTri viTri, BigDecimal dienTich, BigDecimal gia) {

    /** Scoring input of a property, shared by every service that suggests matches. */
    public static DuLieuBdsChamDiem from(BatDongSan bds) {
        return new DuLieuBdsChamDiem(bds.getViTri(), bds.getDienTich(), bds.getGia());
    }
}
