package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

public record GiaoDichListItemResponse(
        Long id,
        String maGd,
        String moTa,
        NhanVienTomTatResponse nhanVien,
        KhachHangTomTatResponse benMua,
        KhachHangTomTatResponse benBan,
        BatDongSanTomTatResponse batDongSan,
        BigDecimal soTien,
        LocalDate ngayGd,
        BigDecimal tyLeHoaHong,
        TinhTrangGiaoDich tinhTrang,
        @Schema(description = "Người đang đăng nhập được xóa giao dịch này hay không") boolean coTheXoa) {
}
