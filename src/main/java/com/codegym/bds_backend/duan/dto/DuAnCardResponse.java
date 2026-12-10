package com.codegym.bds_backend.duan.dto;

import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.duan.LoaiHinhDuAn;
import com.codegym.bds_backend.duan.TinhTrangDuAn;
import java.math.BigDecimal;

public record DuAnCardResponse(
        Long id,
        String maDuAn,
        String ten,
        LoaiHinhDuAn loaiHinh,
        ViTri viTri,
        String diaChi,
        TinhTrangDuAn tinhTrang,
        Integer namBanGiao,
        String anhDaiDien,
        BigDecimal giaMin,
        BigDecimal giaMax) {
}
