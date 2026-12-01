package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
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
        TinhTrangGiaoDich tinhTrang) {
}
