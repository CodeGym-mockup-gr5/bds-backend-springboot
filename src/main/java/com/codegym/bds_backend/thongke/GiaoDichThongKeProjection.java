package com.codegym.bds_backend.thongke;

import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;
import java.time.LocalDate;

public record GiaoDichThongKeProjection(
        Long id,
        String maGd,
        LocalDate ngayGd,
        Long batDongSanId,
        ViTri viTri,
        String diaChi,
        BigDecimal soTien,
        BigDecimal tyLeHoaHong,
        BigDecimal loiNhuan) {
}
