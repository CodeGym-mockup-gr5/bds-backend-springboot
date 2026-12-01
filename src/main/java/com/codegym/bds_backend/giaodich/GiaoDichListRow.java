package com.codegym.bds_backend.giaodich;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Flat row read by {@link GiaoDichRepository#searchList}. The ids and fields of a soft-deleted staff member,
 * customer or property come back as null, so the transaction itself is still listed.
 */
public record GiaoDichListRow(
        Long id,
        String maGd,
        String moTa,
        Long nhanVienId,
        String maNv,
        String tenNhanVien,
        Long benMuaId,
        String maKhMua,
        String tenBenMua,
        Long benBanId,
        String maKhBan,
        String tenBenBan,
        Long batDongSanId,
        String maBds,
        BigDecimal soTien,
        LocalDate ngayGd,
        BigDecimal tyLeHoaHong,
        TinhTrangGiaoDich tinhTrang) {
}
