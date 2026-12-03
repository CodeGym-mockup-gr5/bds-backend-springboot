package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.giaodich.dto.BatDongSanTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.KhachHangTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.NhanVienTomTatResponse;
import org.springframework.stereotype.Component;

@Component
public class GiaoDichMapper {

    public GiaoDichListItemResponse toListItemResponse(GiaoDichListRow row, boolean coTheXoa) {
        return new GiaoDichListItemResponse(
                row.getId(),
                row.getMaGd(),
                row.getMoTa(),
                row.getNhanVienId() == null ? null
                        : new NhanVienTomTatResponse(row.getNhanVienId(), row.getMaNv(), row.getTenNhanVien()),
                khachHang(row.getBenMuaId(), row.getMaKhMua(), row.getTenBenMua()),
                khachHang(row.getBenBanId(), row.getMaKhBan(), row.getTenBenBan()),
                row.getBatDongSanId() == null ? null
                        : new BatDongSanTomTatResponse(row.getBatDongSanId(), row.getMaBds()),
                row.getSoTien(),
                row.getNgayGd(),
                row.getTyLeHoaHong(),
                row.getTinhTrang() == null ? null : TinhTrangGiaoDich.valueOf(row.getTinhTrang()),
                coTheXoa);
    }

    private static KhachHangTomTatResponse khachHang(Long id, String maKh, String hoTen) {
        return id == null ? null : new KhachHangTomTatResponse(id, maKh, hoTen);
    }
}
