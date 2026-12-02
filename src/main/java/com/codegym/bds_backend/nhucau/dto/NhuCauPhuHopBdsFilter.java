package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.math.BigDecimal;

public record NhuCauPhuHopBdsFilter(
        Long khachHangId,
        String tuKhoa,
        LoaiBds loaiBds,
        ViTri viTri,
        BigDecimal dienTichTu,
        BigDecimal dienTichDen,
        Long giaTu,
        Long giaDen,
        TrangThaiNhuCau trangThai) {

    public NhuCauPhuHopBdsFilter {
        tuKhoa = (tuKhoa == null || tuKhoa.isBlank()) ? null : tuKhoa.trim();
    }

    public NhuCauPhuHopBdsFilter withTrangThai(TrangThaiNhuCau trangThaiMoi) {
        return new NhuCauPhuHopBdsFilter(
                khachHangId, tuKhoa, loaiBds, viTri, dienTichTu, dienTichDen, giaTu, giaDen, trangThaiMoi);
    }
}
