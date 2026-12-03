package com.codegym.bds_backend.khachhang.dto;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.khachhang.KhachHang;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "Thông tin chi tiết khách hàng")
public record KhachHangResponse(
        Long id,
        String maKh,
        String hoTen,
        boolean laKhMua,
        boolean laKhBan,
        TrangThaiDuyet trangThaiDuyet,
        @Schema(description = "Lý do Admin từ chối yêu cầu đăng tin bán, chỉ có khi trangThaiDuyet = TU_CHOI")
        String lyDoTuChoi,
        LocalDate ngaySinh,
        GioiTinh gioiTinh,
        String diaChi,
        String soDienThoai,
        String email,
        @Schema(description = "Số CCCD (chỉ Admin thấy, Nhân viên nhận null)")
        String soCccd,
        Long taiKhoanId,
        String tenDangNhap,
        Boolean daDatMatKhau) {

    public static KhachHangResponse fromEntity(KhachHang khachHang, TaiKhoan taiKhoan, boolean showCccd) {
        return new KhachHangResponse(
                khachHang.getId(),
                khachHang.getMaKh(),
                khachHang.getHoTen(),
                khachHang.isLaKhMua(),
                khachHang.isLaKhBan(),
                khachHang.getTrangThaiDuyet(),
                khachHang.getLyDoTuChoi(),
                khachHang.getNgaySinh(),
                khachHang.getGioiTinh(),
                khachHang.getDiaChi(),
                khachHang.getSoDienThoai(),
                khachHang.getEmail(),
                showCccd ? khachHang.getSoCccd() : null,
                taiKhoan != null ? taiKhoan.getId() : null,
                taiKhoan != null ? taiKhoan.getTenDangNhap() : null,
                taiKhoan != null ? taiKhoan.getMatKhauHash() != null : null);
    }
}
