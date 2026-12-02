package com.codegym.bds_backend.thongke;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface GiaoDichThongKeProjection {
    Long getId();

    String getMaGd();

    LocalDate getNgayGd();

    Long getBatDongSanId();

    String getViTri();

    String getDiaChi();

    BigDecimal getSoTien();

    BigDecimal getTyLeHoaHong();

    BigDecimal getLoiNhuan();
}
