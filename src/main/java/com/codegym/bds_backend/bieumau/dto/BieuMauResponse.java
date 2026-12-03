package com.codegym.bds_backend.bieumau.dto;

import com.codegym.bds_backend.bieumau.BieuMau;
import com.codegym.bds_backend.bieumau.TepBieuMauUtil;

public record BieuMauResponse(
        Long id,
        String maBm,
        String tenBieuMau,
        String noiDung,
        String duongDanTep,
        String tenTep,
        String loaiTep
) {
    public static BieuMauResponse fromEntity(BieuMau bieuMau) {
        return new BieuMauResponse(
                bieuMau.getId(),
                bieuMau.getMaBm(),
                bieuMau.getTenBieuMau(),
                bieuMau.getNoiDung(),
                bieuMau.getDuongDanTep(),
                TepBieuMauUtil.layTenTep(bieuMau.getDuongDanTep()),
                TepBieuMauUtil.layLoaiTep(bieuMau.getDuongDanTep())
        );
    }
}
