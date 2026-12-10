package com.codegym.bds_backend.duan;

import java.math.BigDecimal;

public record GiaDuAnRow(Long duAnId, Long soTinDangBan, BigDecimal giaMin, BigDecimal giaMax, BigDecimal tongGiaM2) {
}
