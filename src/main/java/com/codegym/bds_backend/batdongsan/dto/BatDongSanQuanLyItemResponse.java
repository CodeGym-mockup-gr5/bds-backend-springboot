package com.codegym.bds_backend.batdongsan.dto;

import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import java.time.LocalDate;

public record BatDongSanQuanLyItemResponse(
        Long id,
        String maBds,
        Long khachHangId,
        String maKh,
        String tenChuSoHuu,
        TinhTrangBds tinhTrang,
        LocalDate ngayDang) {
}
