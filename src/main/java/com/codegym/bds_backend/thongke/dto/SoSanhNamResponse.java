package com.codegym.bds_backend.thongke.dto;

import java.util.List;

public record SoSanhNamResponse(
        int namA,
        int namB,
        List<SoSanhThangItemResponse> theoThang,
        TongKyResponse tongA,
        TongKyResponse tongB,
        Double phanTramSoGiaoDich,
        Double phanTramThuNhap) {
}
