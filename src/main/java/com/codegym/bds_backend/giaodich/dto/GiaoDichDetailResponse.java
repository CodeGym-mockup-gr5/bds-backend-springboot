package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Chi tiết giao dịch (SRS 5.8.2). Nhân viên, khách hàng, BĐS đã xóa mềm vẫn hiện đủ mã và tên.")
public record GiaoDichDetailResponse(
        Long id,
        String maGd,
        String moTa,
        NhanVienTomTatResponse nhanVien,
        KhachHangTomTatResponse benMua,
        KhachHangTomTatResponse benBan,
        BigDecimal soTien,
        LocalDate ngayGd,
        BigDecimal tyLeHoaHong,
        TinhTrangGiaoDich tinhTrang,
        BatDongSanGiaoDichResponse batDongSan,
        @Schema(description = "Người đang đăng nhập được sửa giao dịch này hay không") boolean coTheSua,
        @Schema(description = "Người đang đăng nhập được xóa giao dịch này hay không") boolean coTheXoa) {
}
