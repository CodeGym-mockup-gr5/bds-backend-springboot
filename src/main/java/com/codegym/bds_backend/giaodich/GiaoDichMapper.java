package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.giaodich.dto.BatDongSanGiaoDichResponse;
import com.codegym.bds_backend.giaodich.dto.BatDongSanTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.KhachHangTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.NhanVienTomTatResponse;
import org.springframework.stereotype.Component;

/** A soft-deleted staff member, customer or property is returned as null; the transaction is still shown. */
@Component
public class GiaoDichMapper {

    public GiaoDichListItemResponse toListItemResponse(GiaoDichListRow row, boolean coTheXoa) {
        return new GiaoDichListItemResponse(
                row.id(),
                row.maGd(),
                row.moTa(),
                nhanVien(row.nhanVienId(), row.maNv(), row.tenNhanVien()),
                khachHang(row.benMuaId(), row.maKhMua(), row.tenBenMua()),
                khachHang(row.benBanId(), row.maKhBan(), row.tenBenBan()),
                row.batDongSanId() == null ? null
                        : new BatDongSanTomTatResponse(row.batDongSanId(), row.maBds()),
                row.soTien(),
                row.ngayGd(),
                row.tyLeHoaHong(),
                row.tinhTrang(),
                coTheXoa);
    }

    public GiaoDichDetailResponse toDetailResponse(GiaoDichDetailRow row, boolean coTheSua, boolean coTheXoa) {
        return new GiaoDichDetailResponse(
                row.id(),
                row.maGd(),
                row.moTa(),
                nhanVien(row.nhanVienId(), row.maNv(), row.tenNhanVien()),
                khachHang(row.benMuaId(), row.maKhMua(), row.tenBenMua()),
                khachHang(row.benBanId(), row.maKhBan(), row.tenBenBan()),
                row.soTien(),
                row.ngayGd(),
                row.tyLeHoaHong(),
                row.tinhTrang(),
                row.batDongSanId() == null ? null
                        : new BatDongSanGiaoDichResponse(
                                row.batDongSanId(),
                                row.maBds(),
                                row.loaiBds(),
                                row.diaChi(),
                                row.viTri(),
                                row.huong(),
                                row.dienTich(),
                                row.ghiChu(),
                                row.tinhTrangBds()),
                coTheSua,
                coTheXoa);
    }

    private static NhanVienTomTatResponse nhanVien(Long id, String maNv, String hoTen) {
        return id == null ? null : new NhanVienTomTatResponse(id, maNv, hoTen);
    }

    private static KhachHangTomTatResponse khachHang(Long id, String maKh, String hoTen) {
        return id == null ? null : new KhachHangTomTatResponse(id, maKh, hoTen);
    }
}
