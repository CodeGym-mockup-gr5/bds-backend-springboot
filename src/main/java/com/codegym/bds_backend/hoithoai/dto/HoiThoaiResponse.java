package com.codegym.bds_backend.hoithoai.dto;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.hoithoai.HoiThoai;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record HoiThoaiResponse(
        Long id,
        BatDongSanTomTat batDongSan,
        KhachHangTomTat khachHang,
        KhachHangTomTat chuSoHuu,
        NhanVienTomTat nhanVienPhuTrach,
        String tinNhanCuoi,
        LocalDateTime tinNhanCuoiLuc,
        int soChuaDoc) {

    public record BatDongSanTomTat(
            Long id, String maBds, LoaiBds loaiBds, String diaChi, BigDecimal gia,
            TinhTrangBds tinhTrang, String anhDaiDien) {
    }

    public record KhachHangTomTat(Long id, String maKh, String hoTen) {
        static KhachHangTomTat of(KhachHang kh) {
            return new KhachHangTomTat(kh.getId(), kh.getMaKh(), kh.getHoTen());
        }
    }

    public record NhanVienTomTat(Long id, String hoTen) {
    }

    public static HoiThoaiResponse fromEntity(HoiThoai hoiThoai, String anhDaiDien, boolean noiBo) {
        BatDongSan bds = hoiThoai.getBatDongSan();
        NhanVien nv = hoiThoai.getNhanVien();
        return new HoiThoaiResponse(
                hoiThoai.getId(),
                new BatDongSanTomTat(bds.getId(), bds.getMaBds(), bds.getLoaiBds(), bds.getDiaChi(),
                        bds.getGia(), bds.getTinhTrang(), anhDaiDien),
                noiBo ? KhachHangTomTat.of(hoiThoai.getKhachHang()) : null,
                noiBo ? KhachHangTomTat.of(bds.getKhachHang()) : null,
                nv == null ? null : new NhanVienTomTat(nv.getId(), nv.getHoTen()),
                hoiThoai.getTinNhanCuoi(),
                hoiThoai.getTinNhanCuoiLuc(),
                noiBo ? hoiThoai.getNoiBoChuaDoc() : hoiThoai.getKhachChuaDoc());
    }
}
