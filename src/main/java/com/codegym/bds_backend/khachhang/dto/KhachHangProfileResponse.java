package com.codegym.bds_backend.khachhang.dto;

import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record KhachHangProfileResponse(
        Long id,
        String maKh,
        String hoTen,
        LocalDate ngaySinh,
        GioiTinh gioiTinh,
        String diaChi,
        String soDienThoai,
        String email,
        String soCccd,
        boolean laKhMua,
        boolean laKhBan,
        TrangThaiDuyet trangThaiDuyet,
        @Schema(description = "Lý do Admin từ chối yêu cầu đăng tin bán, chỉ có khi trangThaiDuyet = TU_CHOI",
                example = "Số CCCD không khớp với giấy tờ")
        String lyDoTuChoi,
        @Schema(description = "Khách được tự sửa số CCCD, email, số điện thoại hay không "
                + "(true khi chưa đăng ký bán hoặc bị từ chối)")
        boolean coTheSuaThongTinDinhDanh) {
}
