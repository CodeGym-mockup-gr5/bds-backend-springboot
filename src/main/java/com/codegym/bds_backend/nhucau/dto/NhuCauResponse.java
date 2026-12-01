package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.math.BigDecimal;

public record NhuCauResponse(
        Long id,
        String maNc,
        Long khachHangId,
        String maKh,
        String tenKhachHang,
        LoaiBds loaiBds,
        ViTri viTri,
        BigDecimal dienTichMin,
        BigDecimal dienTichMax,
        Long giaMin,
        Long giaMax,
        String ghiChu,
        TrangThaiNhuCau trangThai,
        String lyDoTuChoi) {

    public static NhuCauResponse fromEntity(NhuCau nhuCau) {
        KhachHang khachHang = nhuCau.getKhachHang();
        return new NhuCauResponse(
                nhuCau.getId(),
                nhuCau.getMaNc(),
                khachHang.getId(),
                khachHang.getMaKh(),
                khachHang.getHoTen(),
                nhuCau.getLoaiBds(),
                nhuCau.getViTri(),
                nhuCau.getDienTichMin(),
                nhuCau.getDienTichMax(),
                nhuCau.getGiaMin(),
                nhuCau.getGiaMax(),
                nhuCau.getGhiChu(),
                nhuCau.getTrangThai(),
                nhuCau.getLyDoTuChoi());
    }
}
