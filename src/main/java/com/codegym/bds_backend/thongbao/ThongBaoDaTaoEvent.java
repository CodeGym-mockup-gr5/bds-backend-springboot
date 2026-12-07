package com.codegym.bds_backend.thongbao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ThongBaoDaTaoEvent(
        Long thongBaoId,
        String tenThongBao,
        LocalDate ngay,
        LocalDateTime createdAt,
        List<Long> taiKhoanNhanIds) {
}
