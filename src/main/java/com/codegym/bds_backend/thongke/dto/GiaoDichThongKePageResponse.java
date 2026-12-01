package com.codegym.bds_backend.thongke.dto;

import com.codegym.bds_backend.common.response.PageResponse;
import java.math.BigDecimal;

/**
 * Dữ liệu phân trang bảng chi tiết giao dịch thành công và các dòng tổng.
 * Tất cả giá trị tiền tệ trả về theo đơn vị gốc VNĐ.
 */
public record GiaoDichThongKePageResponse(
        String donViTien,
        PageResponse<GiaoDichThongKeItemResponse> chiTietGiaoDich,
        BigDecimal tongGiaCaTrang,
        BigDecimal tongLoiNhuanTrang,
        BigDecimal tongGiaCaKy,
        BigDecimal tongLoiNhuanKy) {
}
