package com.codegym.bds_backend.thongke.dto;

/**
 * Số lượng giao dịch thành công của một tháng trong năm trên biểu đồ thống kê.
 */
public record ThongKeThangItemResponse(int thang, long soGiaoDichThanhCong) {
}
