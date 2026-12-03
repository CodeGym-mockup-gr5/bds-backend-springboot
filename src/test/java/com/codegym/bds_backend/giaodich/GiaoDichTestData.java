package com.codegym.bds_backend.giaodich;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.ChucVu;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Shared test data for the transaction integration tests. Codes are prefixed with "T" to avoid seed data. */
final class GiaoDichTestData {

    static final String ROLE_ADMIN = "ROLE_ADMIN";
    static final String ROLE_NHAN_VIEN = "ROLE_NHAN_VIEN";
    static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";

    private final EntityManager entityManager;

    GiaoDichTestData(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    NhanVien nhanVien(String maNv, String hoTen, String soDienThoai, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setMaNv(maNv);
        nv.setHoTen(hoTen);
        nv.setNgaySinh(LocalDate.of(1995, 1, 1));
        nv.setGioiTinh(GioiTinh.NU);
        nv.setDiaChi("Địa chỉ kiểm thử");
        nv.setSoDienThoai(soDienThoai);
        nv.setEmail(maNv.toLowerCase() + "@kiemthu.local");
        nv.setChucVu(ChucVu.NHAN_VIEN);
        nv.setLaAdmin(laAdmin);
        entityManager.persist(nv);
        return nv;
    }

    TaiKhoan taiKhoan(NhanVien nhanVien) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(nhanVien.getMaNv().toLowerCase());
        taiKhoan.setNhanVien(nhanVien);
        entityManager.persist(taiKhoan);
        return taiKhoan;
    }

    KhachHang khachHang(String maKh, String hoTen, String soDienThoai) {
        KhachHang kh = new KhachHang();
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        kh.setLaKhMua(true);
        kh.setLaKhBan(true);
        kh.setSoDienThoai(soDienThoai);
        entityManager.persist(kh);
        return kh;
    }

    BatDongSan batDongSan(String maBds, KhachHang chuSoHuu) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(maBds);
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi("Địa chỉ BĐS kiểm thử");
        bds.setViTri(ViTri.TRUNG_TAM);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal("80"));
        bds.setGia(new BigDecimal("2000000000"));
        bds.setNgayDang(LocalDate.of(2099, 1, 1));
        entityManager.persist(bds);
        return bds;
    }

    /** Demand matching the default test property: house, centre, 60 to 100 m2, 1.5 to 2.5 billion. */
    NhuCau nhuCau(String maNc, KhachHang khachHang, TrangThaiNhuCau trangThai) {
        NhuCau nhuCau = new NhuCau();
        nhuCau.setMaNc(maNc);
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(LoaiBds.NHA_O);
        nhuCau.setViTri(ViTri.TRUNG_TAM);
        nhuCau.setDienTichMin(new BigDecimal("60"));
        nhuCau.setDienTichMax(new BigDecimal("100"));
        nhuCau.setGiaMin(1_500_000_000L);
        nhuCau.setGiaMax(2_500_000_000L);
        nhuCau.setTrangThai(trangThai);
        entityManager.persist(nhuCau);
        return nhuCau;
    }

    GiaoDich giaoDich(String maGd, LocalDate ngayGd, NhanVien nhanVien, KhachHang benMua, KhachHang benBan,
            BatDongSan batDongSan, TinhTrangGiaoDich tinhTrang) {
        GiaoDich gd = new GiaoDich();
        gd.setMaGd(maGd);
        gd.setMoTa("Mô tả " + maGd);
        gd.setNhanVien(nhanVien);
        gd.setKhMua(benMua);
        gd.setKhBan(benBan);
        gd.setBatDongSan(batDongSan);
        gd.setSoTien(new BigDecimal("2000000000"));
        gd.setNgayGd(ngayGd);
        gd.setTyLeHoaHong(new BigDecimal("1.50"));
        gd.setTinhTrang(tinhTrang);
        entityManager.persist(gd);
        return gd;
    }

    /** Signs in with a real account; the role in the token is what the account claims, not what the DB says. */
    static RequestPostProcessor dangNhap(TaiKhoan taiKhoan, String role) {
        JwtPrincipal principal = new JwtPrincipal(taiKhoan.getId(), taiKhoan.getTenDangNhap(), List.of(role));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(role))));
    }

    static RequestPostProcessor khachHangDangNhap() {
        JwtPrincipal principal = new JwtPrincipal(201L, "kh201", List.of(ROLE_KHACH_HANG));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(ROLE_KHACH_HANG))));
    }
}
