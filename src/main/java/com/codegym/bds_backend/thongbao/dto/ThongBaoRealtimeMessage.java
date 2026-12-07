package com.codegym.bds_backend.thongbao.dto;

import com.codegym.bds_backend.thongbao.ThongBaoDaTaoEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ThongBaoRealtimeMessage(
        String loai,
        Long thongBaoId,
        String tenThongBao,
        LocalDate ngay,
        LocalDateTime createdAt) {
    public static final String LOAI_THONG_BAO_MOI = "THONG_BAO_MOI";

    public static ThongBaoRealtimeMessage fromThongBaoMoi(ThongBaoDaTaoEvent event) {
        return new ThongBaoRealtimeMessage(
                LOAI_THONG_BAO_MOI, event.thongBaoId(), event.tenThongBao(), event.ngay(), event.createdAt());
    }
}
