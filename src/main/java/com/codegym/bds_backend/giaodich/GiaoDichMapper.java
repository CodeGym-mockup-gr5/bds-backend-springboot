package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.giaodich.dto.BatDongSanTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.KhachHangTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.NhanVienTomTatResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import org.springframework.stereotype.Component;

@Component
public class GiaoDichMapper {

    public GiaoDichListItemResponse toListItemResponse(GiaoDich giaoDich) {
        return new GiaoDichListItemResponse(
                giaoDich.getId(),
                giaoDich.getMaGd(),
                toNhanVienResponse(giaoDich.getNhanVien()),
                toKhachHangResponse(giaoDich.getKhMua()),
                toKhachHangResponse(giaoDich.getKhBan()),
                toBatDongSanResponse(giaoDich.getBatDongSan()),
                giaoDich.getSoTien(),
                giaoDich.getNgayGd(),
                giaoDich.getTyLeHoaHong(),
                giaoDich.getTinhTrang());
    }

    private NhanVienTomTatResponse toNhanVienResponse(NhanVien nhanVien) {
        return new NhanVienTomTatResponse(nhanVien.getId(), nhanVien.getMaNv(), nhanVien.getHoTen());
    }

    private KhachHangTomTatResponse toKhachHangResponse(KhachHang khachHang) {
        return new KhachHangTomTatResponse(khachHang.getId(), khachHang.getMaKh(), khachHang.getHoTen());
    }

    private BatDongSanTomTatResponse toBatDongSanResponse(BatDongSan batDongSan) {
        return new BatDongSanTomTatResponse(batDongSan.getId(), batDongSan.getMaBds());
    }
}
