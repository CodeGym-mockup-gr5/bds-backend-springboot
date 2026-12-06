package com.codegym.bds_backend.batdongsan.dto;

import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import java.math.BigDecimal;
import java.time.LocalDate;

public record BatDongSanQuanLyItemResponse(
        Long id,
        String maBds,
        Long khachHangId,
        String maKh,
        String tenChuSoHuu,
        LoaiBds loaiBds,
        BigDecimal dienTich,
        BigDecimal gia,
        TinhTrangBds tinhTrang,
        LocalDate ngayDang) {
}
