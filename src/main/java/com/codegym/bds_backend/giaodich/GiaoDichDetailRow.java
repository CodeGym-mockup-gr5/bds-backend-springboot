package com.codegym.bds_backend.giaodich;

import java.math.BigDecimal;

/**
 * Row read by the native {@link GiaoDichRepository#findDetailById} query. Related staff, customers and property
 * are read even when soft-deleted, so the transaction detail keeps their codes and names (Q10).
 * Enum columns come back as their stored names.
 */
public interface GiaoDichDetailRow extends GiaoDichListRow {
    String getLoaiBds();

    String getDiaChi();

    String getViTri();

    String getHuong();

    BigDecimal getDienTich();

    String getGhiChu();

    String getTinhTrangBds();
}
