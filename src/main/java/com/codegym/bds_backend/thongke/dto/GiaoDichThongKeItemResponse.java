package com.codegym.bds_backend.thongke.dto;

import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Thông tin một giao dịch thành công trong bảng chi tiết thống kê.
 * Các trường tiền tệ ({@code giaCa}, {@code loiNhuan}) tính theo đơn vị gốc VNĐ.
 */
public record GiaoDichThongKeItemResponse(
        Long id,
        String maGiaoDich,
        LocalDate ngayGiaoDich,
        Long batDongSanId,
        ViTri viTri,
        String diaChi,
        String viTriBds,
        BigDecimal giaCa,
        BigDecimal tyLeHoaHong,
        BigDecimal loiNhuan) {
}
