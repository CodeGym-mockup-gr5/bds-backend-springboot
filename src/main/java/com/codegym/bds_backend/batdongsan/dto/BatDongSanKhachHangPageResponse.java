package com.codegym.bds_backend.batdongsan.dto;

import com.codegym.bds_backend.common.response.PageResponse;

public record BatDongSanKhachHangPageResponse(
        KhachHangBdsSummaryResponse khachHang,
        ThongKeBdsKhachHangResponse thongKe,
        PageResponse<BatDongSanKhachHangItemResponse> danhSachBatDongSan) {
}
