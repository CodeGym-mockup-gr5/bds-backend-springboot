package com.codegym.bds_backend.batdongsan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangPageResponse;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.ChucVu;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class BatDongSanKhachHangRepositoryIntegrationTest {
    @Autowired
    private EntityManager entityManager;

    @Autowired
    private BatDongSanKhachHangService batDongSanKhachHangService;

    private Long adminTaiKhoanId;
    private Long staffTaiKhoanId;
    private Long deletedStaffTaiKhoanId;
    private Long khMinhTaiKhoanId;
    private Long khKhacTaiKhoanId;
    private Long khMinhId;
    private Long khKhongCoBdsId;
    private Long khDaXoaId;

    @BeforeEach
    void setUp() {
        NhanVien admin = taoNhanVien("Admin 92", "0988000101", "admin92@example.com", true);
        adminTaiKhoanId = taoTaiKhoan("tk_admin_92", admin, null).getId();

        NhanVien staff = taoNhanVien("Staff 92", "0988000102", "staff92@example.com", false);
        staffTaiKhoanId = taoTaiKhoan("tk_staff_92", staff, null).getId();

        NhanVien deletedStaff = taoNhanVien("Deleted 92", "0988000103", "deleted92@example.com", true);
        deletedStaffTaiKhoanId = taoTaiKhoan("tk_deleted_92", deletedStaff, null).getId();

        KhachHang khMinh = taoKhachHang("KH9912", "Nguyễn Văn Minh", "0988000201", true);
        khMinhId = khMinh.getId();
        khMinhTaiKhoanId = taoTaiKhoan("tk_kh_9912", null, khMinh).getId();

        KhachHang khKhac = taoKhachHang("KH9913", "Trần Thị Lan", "0988000202", true);
        khKhacTaiKhoanId = taoTaiKhoan("tk_kh_9913", null, khKhac).getId();

        KhachHang khRong = taoKhachHang("KH9914", "Lê Hoàng Nam", "0988000203", true);
        khKhongCoBdsId = khRong.getId();

        KhachHang khDaXoa = taoKhachHang("KH9915", "Phạm Văn Xóa", "0988000204", true);
        khDaXoaId = khDaXoa.getId();

        taoBds("BDS9901", khMinh, LoaiBds.NHA_O, "24 Nguyễn Hữu Thọ, Hải Châu, Đà Nẵng",
                ViTri.TRUNG_TAM, Huong.DONG_NAM, "85.00", "3200000000",
                TinhTrangBds.CO_SAN, "Gần trường học", LocalDate.of(2026, 11, 20));
        taoBds("BDS9902", khMinh, LoaiBds.DAT, "Lô 18 Nguyễn Sinh Sắc, Liên Chiểu",
                ViTri.NGOAI_O, Huong.DONG, "120.00", "2400000000",
                TinhTrangBds.CO_SAN, "100% đất thổ cư", LocalDate.of(2026, 11, 18));
        taoBds("BDS9903", khMinh, LoaiBds.NHA_O, "56 Trần Cao Vân, Thanh Khê",
                ViTri.TRUNG_TAM, Huong.NAM, "96.00", "4100000000",
                TinhTrangBds.DA_BAN, "Gần chợ", LocalDate.of(2026, 11, 15));
        BatDongSan bdsDaXoa = taoBds("BDS9904", khMinh, LoaiBds.DAT, "Địa chỉ đã xóa mềm",
                ViTri.NGOAI_O, Huong.BAC, "150.00", "1950000000",
                TinhTrangBds.CO_SAN, null, LocalDate.of(2026, 11, 25));

        taoBds("BDS9999", khKhac, LoaiBds.NHA_O, "99 Đường riêng của KH9913, Hải Châu",
                ViTri.TRUNG_TAM, Huong.TAY, "70.00", "2800000000",
                TinhTrangBds.CO_SAN, null, LocalDate.of(2026, 11, 22));

        entityManager.flush();

        entityManager.createNativeQuery("UPDATE bat_dong_san SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", bdsDaXoa.getId())
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE khach_hang SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", khDaXoaId)
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE nhan_vien SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", deletedStaff.getId())
                .executeUpdate();

        entityManager.clear();
    }

    @Test
    void shouldReturnNewestFirstCountsAndIsolateCustomerProperties() {
        BatDongSanKhachHangPageResponse result = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                adminTaiKhoanId, khMinhId, null, null, 0, 10, null);

        assertEquals("KH9912", result.khachHang().maKh());
        assertEquals("Nguyễn Văn Minh", result.khachHang().hoTen());
        assertEquals("0988000201", result.khachHang().soDienThoai());

        assertEquals(3L, result.thongKe().tatCa());
        assertEquals(2L, result.thongKe().coSan());
        assertEquals(1L, result.thongKe().daBan());

        assertEquals(3L, result.danhSachBatDongSan().totalElements());
        assertEquals("BDS9901", result.danhSachBatDongSan().content().get(0).maBds());
        assertEquals("BDS9902", result.danhSachBatDongSan().content().get(1).maBds());
        assertEquals("BDS9903", result.danhSachBatDongSan().content().get(2).maBds());
    }

    @Test
    void shouldFilterByStatusAndKeywordOnlyWithinTargetCustomer() {
        BatDongSanKhachHangPageResponse daBan = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                adminTaiKhoanId, khMinhId, TinhTrangBds.DA_BAN, null, 0, 10, null);
        assertEquals(3L, daBan.thongKe().tatCa());
        assertEquals(1L, daBan.danhSachBatDongSan().totalElements());
        assertEquals("BDS9903", daBan.danhSachBatDongSan().content().get(0).maBds());

        BatDongSanKhachHangPageResponse timHaiChau = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                adminTaiKhoanId, khMinhId, null, "hải châu", 0, 10, null);
        assertEquals(1L, timHaiChau.danhSachBatDongSan().totalElements());
        assertEquals("BDS9901", timHaiChau.danhSachBatDongSan().content().get(0).maBds());

        BatDongSanKhachHangPageResponse timWildcard = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                adminTaiKhoanId, khMinhId, null, "%", 0, 10, null);
        assertEquals(3L, timWildcard.thongKe().tatCa());
        assertEquals(0L, timWildcard.danhSachBatDongSan().totalElements());
    }

    @Test
    void shouldHandleEmptyCustomerAndEnforceAccessAndSoftDeleteRules() {
        BatDongSanKhachHangPageResponse emptyCustomer = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                staffTaiKhoanId, khKhongCoBdsId, null, null, 0, 10, null);
        assertNull(emptyCustomer.khachHang().soDienThoai());
        assertEquals(0L, emptyCustomer.thongKe().tatCa());
        assertTrue(emptyCustomer.danhSachBatDongSan().content().isEmpty());

        BatDongSanKhachHangPageResponse selfView = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                khMinhTaiKhoanId, khMinhId, null, null, 0, 10, null);
        assertEquals("0988000201", selfView.khachHang().soDienThoai());
        assertEquals(3L, selfView.thongKe().tatCa());

        BusinessException otherCustomer = assertThrows(BusinessException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        khKhacTaiKhoanId, khMinhId, null, null, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, otherCustomer.getStatus());

        assertThrows(NotFoundException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        adminTaiKhoanId, khDaXoaId, null, null, 0, 10, null));

        BusinessException deletedCaller = assertThrows(BusinessException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        deletedStaffTaiKhoanId, khMinhId, null, null, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, deletedCaller.getStatus());
    }

    private NhanVien taoNhanVien(String hoTen, String sdt, String email, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setHoTen(hoTen);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Đà Nẵng");
        nv.setSoDienThoai(sdt);
        nv.setEmail(email);
        nv.setChucVu(ChucVu.NHAN_VIEN);
        nv.setLaAdmin(laAdmin);
        entityManager.persist(nv);
        return nv;
    }

    private TaiKhoan taoTaiKhoan(String tenDangNhap, NhanVien nv, KhachHang kh) {
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap(tenDangNhap);
        tk.setNhanVien(nv);
        tk.setKhachHang(kh);
        entityManager.persist(tk);
        return tk;
    }

    private KhachHang taoKhachHang(String maKh, String hoTen, String sdt, boolean laBan) {
        KhachHang kh = new KhachHang();
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        kh.setSoDienThoai(sdt);
        kh.setLaKhBan(laBan);
        kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        entityManager.persist(kh);
        return kh;
    }

    private BatDongSan taoBds(
            String maBds,
            KhachHang kh,
            LoaiBds loaiBds,
            String diaChi,
            ViTri viTri,
            Huong huong,
            String dienTich,
            String gia,
            TinhTrangBds tinhTrang,
            String ghiChu,
            LocalDate ngayDang) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(maBds);
        bds.setKhachHang(kh);
        bds.setLoaiBds(loaiBds);
        bds.setDiaChi(diaChi);
        bds.setViTri(viTri);
        bds.setHuong(huong);
        bds.setDienTich(new BigDecimal(dienTich));
        bds.setGia(new BigDecimal(gia));
        bds.setTinhTrang(tinhTrang);
        bds.setGhiChu(ghiChu);
        bds.setNgayDang(ngayDang);
        entityManager.persist(bds);
        return bds;
    }
}
