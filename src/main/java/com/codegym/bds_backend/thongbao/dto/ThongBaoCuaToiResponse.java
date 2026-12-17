package com.codegym.bds_backend.thongbao.dto;

import com.codegym.bds_backend.thongbao.ThongBao;
import com.codegym.bds_backend.thongbao.ThongBaoNguoiDung;
import com.codegym.bds_backend.thongbao.ThongBaoTomTat;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ThongBaoCuaToiResponse(
        Long id,
        Long thongBaoId,
        LocalDate ngay,
        String tenThongBao,
        String noiDung,
        String tomTat,
        String tenNguoiTao,
        boolean daXem,
        LocalDateTime xemLuc,
        LocalDateTime createdAt,
        String duongDan) {

    public static ThongBaoCuaToiResponse fromEntity(ThongBaoNguoiDung tbnd) {
        ThongBao tb = tbnd.getThongBao();
        String tenNguoiTao = tb.getNguoiTao() != null ? tb.getNguoiTao().getHoTen() : null;
        return new ThongBaoCuaToiResponse(
                tbnd.getId(),
                tb.getId(),
                tb.getNgay(),
                tb.getTenThongBao(),
                tb.getNoiDung(),
                ThongBaoTomTat.createTomTat(tb.getNoiDung()),
                tenNguoiTao,
                tbnd.isDaXem(),
                tbnd.getXemLuc(),
                tbnd.getCreatedAt(),
                tb.getDuongDan());
    }
}
