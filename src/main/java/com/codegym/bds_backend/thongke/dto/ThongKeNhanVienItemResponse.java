package com.codegym.bds_backend.thongke.dto;

import java.math.BigDecimal;

public record ThongKeNhanVienItemResponse(
        Long nhanVienId,
        String maNv,
        String hoTen,
        long soGiaoDichThanhCong,
        BigDecimal tongGiaTri,
        BigDecimal tongThuNhap) {
}
