package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.khachhang.KhachHang;
import java.math.BigDecimal;
import org.springframework.util.StringUtils;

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
        String maBds = StringUtils.hasText(bds.getMaBds())
                ? bds.getMaBds().trim()
                : MaHienThi.format(MaHienThi.BAT_DONG_SAN, bds.getId());
        String maKh = StringUtils.hasText(chuSoHuu.getMaKh())
                ? chuSoHuu.getMaKh().trim()
                : MaHienThi.format(MaHienThi.KHACH_HANG, chuSoHuu.getId());
        return new BatDongSanNhuCauSummaryResponse(
                bds.getId(),
                maBds,
                chuSoHuu.getId(),
                maKh,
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
