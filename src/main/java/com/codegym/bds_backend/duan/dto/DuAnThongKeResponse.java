package com.codegym.bds_backend.duan.dto;

import java.math.BigDecimal;

public record DuAnThongKeResponse(
        long soTinDangBan,
        BigDecimal giaMin,
        BigDecimal giaMax,
        BigDecimal giaM2TrungBinh) {
}
