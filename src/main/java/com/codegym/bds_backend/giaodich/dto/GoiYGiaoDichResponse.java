package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.goiy.LyDoPhuHop;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Một cặp nhu cầu mua và BĐS có thể giao dịch (SRS 5.8.5)")
public record GoiYGiaoDichResponse(
        NhuCauGoiY nhuCau,
        BatDongSanGoiY batDongSan,
        @Schema(description = "Điểm phù hợp từ bộ chấm điểm dùng chung (ChamDiemGoiY)") int diemPhuHop,
        @Schema(description = "Lý do theo từng tiêu chí, giống gợi ý BĐS cho nhu cầu") List<LyDoPhuHop> lyDo) {

    public record NhuCauGoiY(Long id, String maNc, KhachHangTomTatResponse khachMua) {
    }

    public record BatDongSanGoiY(
            Long id,
            String maBds,
            LoaiBds loaiBds,
            ViTri viTri,
            String diaChi,
            BigDecimal gia,
            BigDecimal dienTich,
            KhachHangTomTatResponse chuSoHuu) {
    }
}
