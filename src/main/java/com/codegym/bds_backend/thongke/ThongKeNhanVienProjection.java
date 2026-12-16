package com.codegym.bds_backend.thongke;

import java.math.BigDecimal;

public interface ThongKeNhanVienProjection {
    Long getNhanVienId();

    String getMaNv();

    String getHoTen();

    Long getSoGiaoDichThanhCong();

    BigDecimal getTongGiaTri();

    BigDecimal getTongThuNhap();
}
