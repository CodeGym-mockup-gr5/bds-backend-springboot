package com.codegym.bds_backend.duan.dto;

import com.codegym.bds_backend.batdongsan.dto.HinhAnhResponse;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.duan.LoaiHinhDuAn;
import com.codegym.bds_backend.duan.TinhTrangDuAn;
import java.math.BigDecimal;
import java.util.List;

public record DuAnDetailResponse(
        Long id,
        String maDuAn,
        String ten,
        LoaiHinhDuAn loaiHinh,
        String chuDauTu,
        String diaChi,
        ViTri viTri,
        BigDecimal viDo,
        BigDecimal kinhDo,
        TinhTrangDuAn tinhTrang,
        Integer namBanGiao,
        BigDecimal tongDienTich,
        Integer soBlock,
        Integer soTang,
        Integer soCan,
        BigDecimal dienTichTu,
        BigDecimal dienTichDen,
        String moTaNgan,
        String noiDung,
        boolean noiBat,
        List<HinhAnhResponse> hinhAnh,
        DuAnThongKeResponse thongKe) {
}
