package com.codegym.bds_backend.thongke.dto;

import java.math.BigDecimal;

public record SoSanhThangItemResponse(
        int thang, long soGiaoDichA, long soGiaoDichB, BigDecimal thuNhapA, BigDecimal thuNhapB) {
}
