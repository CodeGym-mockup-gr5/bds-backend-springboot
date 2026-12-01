package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Flat row read by {@link GiaoDichRepository#findDetailById}. Fields of a soft-deleted staff member,
 * customer or property come back as null, so the transaction can still be shown.
 */
public record GiaoDichDetailRow(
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
        BigDecimal soTien,
        LocalDate ngayGd,
        BigDecimal tyLeHoaHong,
        TinhTrangGiaoDich tinhTrang,
        Long batDongSanId,
        String maBds,
        LoaiBds loaiBds,
        String diaChi,
        ViTri viTri,
        Huong huong,
        BigDecimal dienTich,
        String ghiChu,
        TinhTrangBds tinhTrangBds) {
}
