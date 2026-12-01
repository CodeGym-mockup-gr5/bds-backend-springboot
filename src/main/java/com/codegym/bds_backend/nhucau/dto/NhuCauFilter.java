package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.math.BigDecimal;

public record NhuCauFilter(
        TrangThaiNhuCau trangThai, LoaiBds loaiBds, ViTri viTri, BigDecimal dienTich, String q) {

    public NhuCauFilter {
        q = (q == null || q.isBlank()) ? null : q.trim();
    }

    public NhuCauFilter withTrangThai(TrangThaiNhuCau trangThaiMoi) {
        return new NhuCauFilter(trangThaiMoi, loaiBds, viTri, dienTich, q);
    }
}
