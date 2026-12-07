package com.codegym.bds_backend.thongbao.dto;

import com.codegym.bds_backend.thongbao.ThongBao;
import com.codegym.bds_backend.thongbao.ThongBaoTomTat;
import java.time.LocalDate;

public record ThongBaoPublicResponse(
        Long id,
        LocalDate ngay,
        String tenThongBao,
        String noiDung,
        String tomTat
) {
    public static ThongBaoPublicResponse fromEntity(ThongBao thongBao) {
        return new ThongBaoPublicResponse(
                thongBao.getId(),
                thongBao.getNgay(),
                thongBao.getTenThongBao(),
                thongBao.getNoiDung(),
                ThongBaoTomTat.createTomTat(thongBao.getNoiDung())
        );
    }
}