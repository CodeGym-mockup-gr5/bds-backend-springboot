package com.codegym.bds_backend.thongke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.giaodich.GiaoDich;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKeItemResponse;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKePageResponse;
import com.codegym.bds_backend.thongke.dto.SoSanhNamResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeNhanVienItemResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeNhanVienResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeResponse;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ThongKeRepositoryIntegrationTest {
    private static final int NAM_TEST = 2099;
    private static final int NAM_RONG = 2098;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ThongKeService thongKeService;

    private Long adminTaiKhoanId;
    private Long deletedAdminTaiKhoanId;
    private Long nonAdminTaiKhoanId;
    private Long bdsDaXoaId;
    private Long adminId;
    private Long staffId;
    private Long khMuaId;
    private Long khBanId;

    @BeforeEach
    void setUp() {
        NhanVien admin = taoNhanVien("Admin Test 2099", "0999000101", "tk.admin.2099@example.com", true);
        TaiKhoan tkAdmin = taoTaiKhoan("tk_admin_2099", admin);
        adminTaiKhoanId = tkAdmin.getId();

        NhanVien deletedAdmin = taoNhanVien(
                "Admin Deleted 2099", "0999000102", "tk.deleted.2099@example.com", true);
        TaiKhoan tkDeletedAdmin = taoTaiKhoan("tk_deleted_2099", deletedAdmin);
        deletedAdminTaiKhoanId = tkDeletedAdmin.getId();

        NhanVien staff = taoNhanVien("Staff Test 2099", "0999000103", "tk.staff.2099@example.com", false);
        TaiKhoan tkStaff = taoTaiKhoan("tk_staff_2099", staff);
        nonAdminTaiKhoanId = tkStaff.getId();

        KhachHang khMua = taoKhachHang("Khách Mua 2099", "0999000201", true, false);
        KhachHang khBan = taoKhachHang("Khách Bán 2099", "0999000202", false, true);

        BatDongSan bdsActive = taoBds(
                khBan,
                ViTri.TRUNG_TAM,
                "Số 17 đường Nguyễn Văn Linh, quận Hải Châu, Đà Nẵng",
                new BigDecimal("2000000000"),
                TinhTrangBds.DA_BAN);
        BatDongSan bdsDeleted = taoBds(
                khBan,
                ViTri.NGOAI_O,
                "Số 8 đường Phạm Văn Đồng, TP. Thủ Đức, TP. Hồ Chí Minh",
                new BigDecimal("4000000000"),
                TinhTrangBds.DA_BAN);
        bdsDaXoaId = bdsDeleted.getId();
        BatDongSan bdsOther = taoBds(
                khBan,
                ViTri.TRUNG_TAM,
                "Lô 12 đường Nguyễn Chí Thanh, quận Đống Đa, Hà Nội",
                new BigDecimal("3000000000"),
                TinhTrangBds.CO_SAN);

        taoGiaoDich(
                "GD9901",
                admin,
                khMua,
                khBan,
                bdsActive,
                new BigDecimal("2000000000"),
                LocalDate.of(NAM_TEST, 6, 15),
                new BigDecimal("1.50"),
                TinhTrangGiaoDich.THANH_CONG);
        taoGiaoDich(
                "GD9902",
                admin,
                khMua,
                khBan,
                bdsDeleted,
                new BigDecimal("4000000000"),
                LocalDate.of(NAM_TEST, 8, 20),
                new BigDecimal("2.00"),
                TinhTrangGiaoDich.THANH_CONG);
        taoGiaoDich(
                "GD9903",
                admin,
                khMua,
                khBan,
                bdsOther,
                new BigDecimal("5000000000"),
                LocalDate.of(NAM_TEST, 8, 25),
                new BigDecimal("2.00"),
                TinhTrangGiaoDich.DANG_XU_LY);
        taoGiaoDich(
                "GD9904",
                admin,
                khMua,
                khBan,
                bdsOther,
                new BigDecimal("3000000000"),
                LocalDate.of(NAM_TEST, 9, 10),
                new BigDecimal("1.00"),
                TinhTrangGiaoDich.THAT_BAI);
        GiaoDich gdDaXoa = taoGiaoDich(
                "GD9905",
                admin,
                khMua,
                khBan,
                bdsOther,
                new BigDecimal("1500000000"),
                LocalDate.of(NAM_TEST, 6, 20),
                new BigDecimal("2.00"),
                TinhTrangGiaoDich.THANH_CONG);

        entityManager.flush();

        entityManager.createNativeQuery("UPDATE bat_dong_san SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", bdsDaXoaId)
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE giao_dich SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", gdDaXoa.getId())
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE nhan_vien SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", deletedAdmin.getId())
                .executeUpdate();

        adminId = admin.getId();
        staffId = staff.getId();
        khMuaId = khMua.getId();
        khBanId = khBan.getId();
        entityManager.clear();
    }

    @Test
    void shouldTraKyTruocNullPhanTramKhiNamTruocBangKhong() {
        ThongKeResponse result = thongKeService.getThongKe(adminTaiKhoanId, NAM_TEST, null, 0, 10);

        assertEquals(0L, result.kyTruoc().soGiaoDichThanhCong());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.kyTruoc().tongThuNhap()));
        assertNull(result.phanTramSoGiaoDich());
        assertNull(result.phanTramThuNhap());
    }

    @Test
    void shouldLayThang12NamTruocLamKyTruocCuaThang1() {
        themGiaoDich("GD9911", staffId, LocalDate.of(NAM_TEST, 1, 5), "1000000000", TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9912", staffId, LocalDate.of(NAM_TEST, 1, 6), "1000000000", TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9913", staffId, LocalDate.of(NAM_RONG, 12, 31), "1000000000",
                TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9914", staffId, LocalDate.of(NAM_RONG, 11, 30), "9000000000",
                TinhTrangGiaoDich.THANH_CONG);

        ThongKeResponse result = thongKeService.getThongKe(adminTaiKhoanId, NAM_TEST, 1, 0, 10);

        assertEquals(2L, result.soGiaoDichThanhCong());
        assertEquals(1L, result.kyTruoc().soGiaoDichThanhCong());
        assertEquals(0, new BigDecimal("10000000").compareTo(result.kyTruoc().tongThuNhap()));
        assertEquals(100.0, result.phanTramSoGiaoDich());
        assertEquals(100.0, result.phanTramThuNhap());
    }

    @Test
    void shouldSoSanhHaiNamDu12ThangVaBoGiaoDichKhongTinh() {
        themGiaoDich("GD9921", staffId, LocalDate.of(NAM_RONG, 6, 1), "3000000000", TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9922", staffId, LocalDate.of(NAM_RONG, 6, 2), "3000000000", TinhTrangGiaoDich.THAT_BAI);

        SoSanhNamResponse result = thongKeService.compareNam(adminTaiKhoanId, NAM_TEST, NAM_RONG);

        assertEquals(NAM_TEST, result.namA());
        assertEquals(NAM_RONG, result.namB());
        assertEquals(12, result.theoThang().size());
        assertEquals(1, result.theoThang().get(0).thang());
        assertEquals(1L, result.theoThang().get(5).soGiaoDichA());
        assertEquals(1L, result.theoThang().get(5).soGiaoDichB());
        assertEquals(0, new BigDecimal("30000000").compareTo(result.theoThang().get(5).thuNhapA()));
        assertEquals(0, new BigDecimal("30000000").compareTo(result.theoThang().get(5).thuNhapB()));
        assertEquals(1L, result.theoThang().get(7).soGiaoDichA());
        assertEquals(0L, result.theoThang().get(7).soGiaoDichB());
        assertEquals(0L, result.theoThang().get(8).soGiaoDichA());
        assertEquals(2L, result.tongA().soGiaoDichThanhCong());
        assertEquals(0, new BigDecimal("110000000").compareTo(result.tongA().tongThuNhap()));
        assertEquals(1L, result.tongB().soGiaoDichThanhCong());
        assertEquals(100.0, result.phanTramSoGiaoDich());
        assertEquals(266.7, result.phanTramThuNhap());
    }

    @Test
    void shouldBaoLoiKhiHaiNamTrungNhau() {
        BusinessException loi = assertThrows(BusinessException.class,
                () -> thongKeService.compareNam(adminTaiKhoanId, NAM_TEST, NAM_TEST));

        assertEquals(HttpStatus.BAD_REQUEST, loi.getStatus());
        assertEquals("Vui lòng chọn hai năm khác nhau", loi.getMessage());
    }

    @Test
    void shouldXepHangNhanVienTheoThuNhapRoiSoGiaoDich() {
        themGiaoDich("GD9931", staffId, LocalDate.of(NAM_TEST, 3, 1), "5500000000", TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9932", staffId, LocalDate.of(NAM_TEST, 3, 2), "9000000000", TinhTrangGiaoDich.THAT_BAI);

        ThongKeNhanVienResponse result = thongKeService.getThongKeNhanVien(adminTaiKhoanId, NAM_TEST, null);

        assertEquals(NAM_TEST, result.nam());
        assertNull(result.thang());
        List<ThongKeNhanVienItemResponse> items = result.items();
        assertEquals(2, items.size());
        assertEquals(adminId, items.get(0).nhanVienId());
        assertEquals("Admin Test 2099", items.get(0).hoTen());
        assertEquals(2L, items.get(0).soGiaoDichThanhCong());
        assertEquals(0, new BigDecimal("6000000000").compareTo(items.get(0).tongGiaTri()));
        assertEquals(0, new BigDecimal("110000000").compareTo(items.get(0).tongThuNhap()));
        assertEquals(staffId, items.get(1).nhanVienId());
        assertEquals(1L, items.get(1).soGiaoDichThanhCong());
        assertEquals(0, new BigDecimal("55000000").compareTo(items.get(1).tongThuNhap()));

        themGiaoDich("GD9933", staffId, LocalDate.of(NAM_TEST, 3, 3), "6000000000", TinhTrangGiaoDich.THANH_CONG);
        List<ThongKeNhanVienItemResponse> sauKhiThem =
                thongKeService.getThongKeNhanVien(adminTaiKhoanId, NAM_TEST, null).items();
        assertEquals(staffId, sauKhiThem.get(0).nhanVienId());
        assertEquals(adminId, sauKhiThem.get(1).nhanVienId());

        assertTrue(thongKeService.getThongKeNhanVien(adminTaiKhoanId, NAM_TEST, 9).items().isEmpty());
    }

    @Test
    void shouldXepNhanVienNhieuGiaoDichHonLenTruocKhiBangThuNhap() {
        themGiaoDich("GD9941", staffId, LocalDate.of(NAM_TEST, 6, 1), "5000000000", TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9942", staffId, LocalDate.of(NAM_TEST, 6, 2), "5000000000", TinhTrangGiaoDich.THANH_CONG);
        themGiaoDich("GD9943", staffId, LocalDate.of(NAM_TEST, 6, 3), "1000000000", TinhTrangGiaoDich.THANH_CONG);

        List<ThongKeNhanVienItemResponse> items =
                thongKeService.getThongKeNhanVien(adminTaiKhoanId, NAM_TEST, null).items();

        assertEquals(0, items.get(0).tongThuNhap().compareTo(items.get(1).tongThuNhap()));
        assertEquals(staffId, items.get(0).nhanVienId());
        assertEquals(3L, items.get(0).soGiaoDichThanhCong());
    }

    private void themGiaoDich(String maGd, Long nhanVienId, LocalDate ngayGd, String soTien, TinhTrangGiaoDich tt) {
        taoGiaoDich(
                maGd,
                entityManager.getReference(NhanVien.class, nhanVienId),
                entityManager.getReference(KhachHang.class, khMuaId),
                entityManager.getReference(KhachHang.class, khBanId),
                taoBds(entityManager.getReference(KhachHang.class, khBanId), ViTri.TRUNG_TAM, "Địa chỉ " + maGd,
                        new BigDecimal(soTien), TinhTrangBds.DA_BAN),
                new BigDecimal(soTien),
                ngayGd,
                new BigDecimal("1.00"),
                tt);
        entityManager.flush();
    }

    @Test
    void shouldAggregate2099AndPreserveSoftDeletedBdsLocationInReport() {
        ThongKeResponse result = thongKeService.getThongKe(adminTaiKhoanId, NAM_TEST, null, 0, 10);

        assertEquals(NAM_TEST, result.nam());
        assertEquals("VND", result.donViTien());
        assertTrue(result.danhSachNam().contains(NAM_TEST));
        assertEquals(2L, result.soGiaoDichThanhCong());
        assertEquals(0, new BigDecimal("110000000").compareTo(result.tongThuNhap()));
        assertEquals(0, new BigDecimal("6000000000").compareTo(result.tongGiaCaKy()));
        assertEquals(0, new BigDecimal("110000000").compareTo(result.tongLoiNhuanKy()));
        assertEquals(0, new BigDecimal("6000000000").compareTo(result.tongGiaCaTrang()));
        assertEquals(0, new BigDecimal("110000000").compareTo(result.tongLoiNhuanTrang()));

        assertEquals(12, result.bieuDoTheoThang().size());
        assertEquals(1L, result.bieuDoTheoThang().get(5).soGiaoDichThanhCong());
        assertEquals(1L, result.bieuDoTheoThang().get(7).soGiaoDichThanhCong());
        assertEquals(0L, result.bieuDoTheoThang().get(8).soGiaoDichThanhCong());

        List<GiaoDichThongKeItemResponse> rows = result.chiTietGiaoDich().content();
        assertEquals(2, rows.size());

        GiaoDichThongKeItemResponse gdBdsDaXoa = rows.get(0);
        assertEquals("GD9902", gdBdsDaXoa.maGiaoDich());
        assertEquals(LocalDate.of(NAM_TEST, 8, 20), gdBdsDaXoa.ngayGiaoDich());
        assertEquals(bdsDaXoaId, gdBdsDaXoa.batDongSanId());
        assertEquals(ViTri.NGOAI_O, gdBdsDaXoa.viTri());
        assertEquals("Số 8 đường Phạm Văn Đồng, TP. Thủ Đức, TP. Hồ Chí Minh", gdBdsDaXoa.diaChi());
        assertEquals("Ngoại ô · Thủ Đức", gdBdsDaXoa.viTriBds());
        assertEquals(0, new BigDecimal("80000000").compareTo(gdBdsDaXoa.loiNhuan()));

        GiaoDichThongKeItemResponse gdActive = rows.get(1);
        assertEquals("GD9901", gdActive.maGiaoDich());
        assertEquals(ViTri.TRUNG_TAM, gdActive.viTri());
        assertEquals("Trung tâm · Hải Châu", gdActive.viTriBds());
        assertEquals(0, new BigDecimal("30000000").compareTo(gdActive.loiNhuan()));
    }

    @Test
    void shouldFilterMonth8AndHandleEmptyYear2098Cleanly() {
        GiaoDichThongKePageResponse thang8 =
                thongKeService.getChiTietGiaoDich(adminTaiKhoanId, NAM_TEST, 8, 0, 10);
        assertEquals(1L, thang8.chiTietGiaoDich().totalElements());
        assertEquals("GD9902", thang8.chiTietGiaoDich().content().get(0).maGiaoDich());
        assertEquals("Ngoại ô · Thủ Đức", thang8.chiTietGiaoDich().content().get(0).viTriBds());
        assertEquals(0, new BigDecimal("80000000").compareTo(thang8.tongLoiNhuanKy()));

        ThongKeResponse namRong = thongKeService.getThongKe(adminTaiKhoanId, NAM_RONG, null, 0, 10);
        assertEquals(NAM_RONG, namRong.nam());
        assertTrue(namRong.danhSachNam().contains(NAM_RONG));
        assertTrue(namRong.danhSachNam().contains(NAM_TEST));
        assertEquals(0L, namRong.soGiaoDichThanhCong());
        assertEquals(0, BigDecimal.ZERO.compareTo(namRong.tongThuNhap()));
        assertTrue(namRong.chiTietGiaoDich().content().isEmpty());
    }

    @Test
    void shouldRejectDeletedOrNonAdminAccountFromDatabase() {
        BusinessException loiDeletedAdmin = assertThrows(BusinessException.class,
                () -> thongKeService.getThongKe(deletedAdminTaiKhoanId, NAM_TEST, null, 0, 10));
        assertEquals(HttpStatus.UNAUTHORIZED, loiDeletedAdmin.getStatus());

        BusinessException loiNhanVien = assertThrows(BusinessException.class,
                () -> thongKeService.getThongKe(nonAdminTaiKhoanId, NAM_TEST, null, 0, 10));
        assertEquals(HttpStatus.FORBIDDEN, loiNhanVien.getStatus());
    }

    private NhanVien taoNhanVien(String hoTen, String sdt, String email, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setHoTen(hoTen);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Hà Nội");
        nv.setSoDienThoai(sdt);
        nv.setEmail(email);
        nv.setChucVu("NHAN_VIEN");
        nv.setLaAdmin(laAdmin);
        entityManager.persist(nv);
        return nv;
    }

    private TaiKhoan taoTaiKhoan(String tenDangNhap, NhanVien nhanVien) {
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap(tenDangNhap);
        tk.setNhanVien(nhanVien);
        entityManager.persist(tk);
        return tk;
    }

    private KhachHang taoKhachHang(String hoTen, String sdt, boolean laMua, boolean laBan) {
        KhachHang kh = new KhachHang();
        kh.setHoTen(hoTen);
        kh.setSoDienThoai(sdt);
        kh.setLaKhMua(laMua);
        kh.setLaKhBan(laBan);
        kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        entityManager.persist(kh);
        return kh;
    }

    private BatDongSan taoBds(
            KhachHang khBan, ViTri viTri, String diaChi, BigDecimal gia, TinhTrangBds tinhTrang) {
        BatDongSan bds = new BatDongSan();
        bds.setKhachHang(khBan);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi(diaChi);
        bds.setViTri(viTri);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal("100.00"));
        bds.setGia(gia);
        bds.setTinhTrang(tinhTrang);
        bds.setNgayDang(LocalDate.of(NAM_TEST, 1, 10));
        entityManager.persist(bds);
        return bds;
    }

    private GiaoDich taoGiaoDich(
            String maGd,
            NhanVien nhanVien,
            KhachHang khMua,
            KhachHang khBan,
            BatDongSan bds,
            BigDecimal soTien,
            LocalDate ngayGd,
            BigDecimal tyLeHoaHong,
            TinhTrangGiaoDich tinhTrang) {
        GiaoDich gd = new GiaoDich();
        gd.setMaGd(maGd);
        gd.setNhanVien(nhanVien);
        gd.setKhMua(khMua);
        gd.setKhBan(khBan);
        gd.setBatDongSan(bds);
        gd.setSoTien(soTien);
        gd.setNgayGd(ngayGd);
        gd.setTyLeHoaHong(tyLeHoaHong);
        gd.setTinhTrang(tinhTrang);
        entityManager.persist(gd);
        return gd;
    }
}
