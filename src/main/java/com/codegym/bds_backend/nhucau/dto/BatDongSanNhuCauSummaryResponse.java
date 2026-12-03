package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.khachhang.KhachHang;
import java.math.BigDecimal;

public record BatDongSanNhuCauSummaryResponse(
        Long id,
        String maBds,
        Long khachHangId,
        String maKh,
        String tenChuSoHuu,
        LoaiBds loaiBds,
        String diaChi,
        ViTri viTri,
        Huong huong,
        BigDecimal dienTich,
        BigDecimal gia,
        TinhTrangBds tinhTrang) {

    public static BatDongSanNhuCauSummaryResponse fromEntity(BatDongSan bds, KhachHang chuSoHuu) {
        return new BatDongSanNhuCauSummaryResponse(
                bds.getId(),
                bds.getMaBds(),
                chuSoHuu.getId(),
                chuSoHuu.getMaKh(),
                chuSoHuu.getHoTen(),
                bds.getLoaiBds(),
                bds.getDiaChi(),
                bds.getViTri(),
                bds.getHuong(),
                bds.getDienTich(),
                bds.getGia(),
                bds.getTinhTrang());
    }
}
