package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.giaodich.dto.BatDongSanTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.KhachHangTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.NhanVienTomTatResponse;
import org.springframework.stereotype.Component;

@Component
public class GiaoDichMapper {

    /** A soft-deleted staff member, customer or property is returned as null; the transaction is still listed. */
    public GiaoDichListItemResponse toListItemResponse(GiaoDichListRow row) {
        return new GiaoDichListItemResponse(
                row.id(),
                row.maGd(),
                row.moTa(),
                row.nhanVienId() == null ? null
                        : new NhanVienTomTatResponse(row.nhanVienId(), row.maNv(), row.tenNhanVien()),
                row.benMuaId() == null ? null
                        : new KhachHangTomTatResponse(row.benMuaId(), row.maKhMua(), row.tenBenMua()),
                row.benBanId() == null ? null
                        : new KhachHangTomTatResponse(row.benBanId(), row.maKhBan(), row.tenBenBan()),
                row.batDongSanId() == null ? null
                        : new BatDongSanTomTatResponse(row.batDongSanId(), row.maBds()),
                row.soTien(),
                row.ngayGd(),
                row.tyLeHoaHong(),
                row.tinhTrang());
    }
}
