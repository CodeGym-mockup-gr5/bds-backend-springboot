package com.codegym.bds_backend.khachhang.dto;

import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.khachhang.KhachHang;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin tóm tắt khách hàng trong danh sách")
public record KhachHangListItemResponse(
        Long id,
        String maKh,
        String hoTen,
        boolean laKhMua,
        boolean laKhBan,
        TrangThaiDuyet trangThaiDuyet,
        @Schema(description = "Lý do Admin từ chối yêu cầu đăng tin bán, chỉ có khi trangThaiDuyet = TU_CHOI")
        String lyDoTuChoi,
        String soDienThoai,
        String email) {

    public static KhachHangListItemResponse fromEntity(KhachHang khachHang) {
        return new KhachHangListItemResponse(
                khachHang.getId(),
                khachHang.getMaKh(),
                khachHang.getHoTen(),
                khachHang.isLaKhMua(),
                khachHang.isLaKhBan(),
                khachHang.getTrangThaiDuyet(),
                khachHang.getLyDoTuChoi(),
                khachHang.getSoDienThoai(),
                khachHang.getEmail());
    }
}
