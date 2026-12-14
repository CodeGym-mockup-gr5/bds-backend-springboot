package com.codegym.bds_backend.hoithoai.dto;

import com.codegym.bds_backend.hoithoai.TinNhan;
import java.time.LocalDateTime;

public record TinNhanResponse(
        Long id,
        Long hoiThoaiId,
        String noiDung,
        boolean laNoiBo,
        String tenNguoiGui,
        Long nguoiGuiTaiKhoanId,
        LocalDateTime guiLuc,
        boolean cuaToi) {

    public static TinNhanResponse fromEntity(TinNhan tinNhan, Long taiKhoanNguoiGoiId) {
        Long nguoiGuiId = tinNhan.getNguoiGui().getId();
        return new TinNhanResponse(
                tinNhan.getId(),
                tinNhan.getHoiThoai().getId(),
                tinNhan.getNoiDung(),
                tinNhan.isLaNoiBo(),
                tinNhan.getNguoiGui().hoTenChuSoHuu(),
                nguoiGuiId,
                tinNhan.getCreatedAt(),
                nguoiGuiId.equals(taiKhoanNguoiGoiId));
    }
}
