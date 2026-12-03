package com.codegym.bds_backend.giaodich;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Row read by the native {@link GiaoDichRepository#searchList} query. Related staff, customers and property
 * are read even when soft-deleted, so the transaction history keeps their codes and names (Q10).
 */
public interface GiaoDichListRow {
    Long getId();

    String getMaGd();

    String getMoTa();

    Long getNhanVienId();

    String getMaNv();

    String getTenNhanVien();

    Long getBenMuaId();

    String getMaKhMua();

    String getTenBenMua();

    Long getBenBanId();

    String getMaKhBan();

    String getTenBenBan();

    Long getBatDongSanId();

    String getMaBds();

    BigDecimal getSoTien();

    LocalDate getNgayGd();

    BigDecimal getTyLeHoaHong();

    String getTinhTrang();
}
