package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Thông tin bất động sản của giao dịch (SRS 5.8.2)")
public record BatDongSanGiaoDichResponse(
        Long id,
        String maBds,
        LoaiBds loaiBds,
        String diaChi,
        ViTri viTri,
        Huong huong,
        BigDecimal dienTich,
        String ghiChu,
        TinhTrangBds tinhTrang) {
}
