package com.codegym.bds_backend.thongke.dto;

import com.codegym.bds_backend.common.response.PageResponse;
import java.math.BigDecimal;
import java.util.List;

/**
 * Dữ liệu tổng hợp cho màn hình Thống kê của Admin.
 * Mọi giá trị tiền tệ ({@code tongThuNhap}, {@code giaCa}, {@code loiNhuan},
 * {@code tongGiaCaTrang}, {@code tongLoiNhuanTrang}, {@code tongGiaCaKy},
 * {@code tongLoiNhuanKy}) đều được trả về theo đơn vị gốc VNĐ ({@code donViTien = "VND"}).
 */
public record ThongKeResponse(
        Integer nam,
        Integer thang,
        List<Integer> danhSachNam,
        String donViTien,
        long soGiaoDichThanhCong,
        BigDecimal tongThuNhap,
        List<ThongKeThangItemResponse> bieuDoTheoThang,
        PageResponse<GiaoDichThongKeItemResponse> chiTietGiaoDich,
        BigDecimal tongGiaCaTrang,
        BigDecimal tongLoiNhuanTrang,
        BigDecimal tongGiaCaKy,
        BigDecimal tongLoiNhuanKy,
        TongKyResponse kyTruoc,
        Double phanTramSoGiaoDich,
        Double phanTramThuNhap) {
}
