package com.codegym.bds_backend.nhatky.dto;

import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyHoatDong;
import java.time.LocalDateTime;

public record NhatKyResponse(
        Long id,
        LocalDateTime thoiDiem,
        Long taiKhoanId,
        String tenDangNhap,
        String vaiTro,
        HanhDongNhatKy hanhDong,
        String doiTuong,
        String doiTuongId,
        String moTa,
        String requestId) {

    public static NhatKyResponse fromEntity(NhatKyHoatDong nhatKy) {
        return new NhatKyResponse(
                nhatKy.getId(),
                nhatKy.getThoiDiem(),
                nhatKy.getTaiKhoanId(),
                nhatKy.getTenDangNhap(),
                nhatKy.getVaiTro(),
                nhatKy.getHanhDong(),
                nhatKy.getDoiTuong(),
                nhatKy.getDoiTuongId(),
                nhatKy.getMoTa(),
                nhatKy.getRequestId());
    }
}
