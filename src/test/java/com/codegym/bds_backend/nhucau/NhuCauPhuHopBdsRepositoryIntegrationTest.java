package com.codegym.bds_backend.nhucau;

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
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.ChucVu;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsItemResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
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
class NhuCauPhuHopBdsRepositoryIntegrationTest {
    @Autowired
    private EntityManager entityManager;

    @Autowired
    private NhuCauPhuHopBdsService nhuCauPhuHopBdsService;

    private Long adminTaiKhoanId;
    private Long staffTaiKhoanId;
    private Long khachTaiKhoanId;
    private Long bdsChinhId;
    private Long bdsDaBanId;
    private Long bdsGiaLonId;
    private Long bdsKhongCoNhuCauId;
    private Long bdsDaXoaId;
    private Long bdsChuDaXoaId;

    @BeforeEach
    void setUp() {
        NhanVien admin = taoNhanVien("Admin 97", "0988001101", "admin97@example.com", true);
        adminTaiKhoanId = taoTaiKhoan("tk_admin_97", admin, null).getId();

        NhanVien staff = taoNhanVien("Staff 97", "0988001102", "staff97@example.com", false);
        staffTaiKhoanId = taoTaiKhoan("tk_staff_97", staff, null).getId();

        KhachHang chuBds = taoKhachHang("KH97001", "Nguyễn Văn An", "0988001201");
        khachTaiKhoanId = taoTaiKhoan("tk_kh_97001", null, chuBds).getId();

        KhachHang khMua1 = taoKhachHang("KH97002", "Trần Thị Bình", "0988001202");
        KhachHang khMua2 = taoKhachHang("KH97003", "Lê Hoàng Nam", "0988001203");
        KhachHang khDaXoa = taoKhachHang("KH97004", "Phạm Đã Xóa", "0988001204");

        BatDongSan bdsChinh = taoBds("BDS97001", chuBds, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "4000.00", "2700000000", TinhTrangBds.CO_SAN);
        bdsChinhId = bdsChinh.getId();

        BatDongSan bdsDaBan = taoBds("BDS97002", chuBds, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "4000.00", "2700000000", TinhTrangBds.DA_BAN);
        bdsDaBanId = bdsDaBan.getId();

        BatDongSan bdsGiaLon = taoBds(null, chuBds, LoaiBds.DAT, ViTri.TRUNG_TAM,
                "5000.00", "15000000000", TinhTrangBds.CO_SAN);
        bdsGiaLonId = bdsGiaLon.getId();

        BatDongSan bdsKhongKhop = taoBds("BDS97004", chuBds, LoaiBds.DAT, ViTri.NGOAI_O,
                "9999.00", "99000000000", TinhTrangBds.CO_SAN);
        bdsKhongCoNhuCauId = bdsKhongKhop.getId();

        BatDongSan bdsDaXoa = taoBds("BDS97005", chuBds, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "4000.00", "2700000000", TinhTrangBds.CO_SAN);
        bdsDaXoaId = bdsDaXoa.getId();

        BatDongSan bdsChuDaXoa = taoBds("BDS97006", khDaXoa, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "4000.00", "2700000000", TinhTrangBds.CO_SAN);
        bdsChuDaXoaId = bdsChuDaXoa.getId();

        taoNhuCau("NC97001", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97002", khMua2, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4800.00",
                3_500_000_000L, 4_500_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97003", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                null, null, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97004", khMua2, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "3900.00", "4200.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97005", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "4800.00", "5200.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97006", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_000_000_000L, 2_400_000_000L, TrangThaiNhuCau.DA_DUYET);

        taoNhuCau("NC97007", khMua2, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "3600.00", "4400.00",
                2_000_000_000L, 2_400_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97008", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_000_000_000L, 2_300_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97009", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "5200.00", "6000.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97010", chuBds, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97011", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.CHO_DUYET);
        taoNhuCau("NC97012", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.TU_CHOI);
        taoNhuCau("NC97013", khMua1, LoaiBds.DAT, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        NhuCau ncDaXoa = taoNhuCau("NC97014", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC97015", khDaXoa, LoaiBds.NHA_O, ViTri.NGOAI_O, "3600.00", "4400.00",
                2_500_000_000L, 3_000_000_000L, TrangThaiNhuCau.DA_DUYET);

        taoNhuCau("NC97016", khMua1, LoaiBds.DAT, ViTri.TRUNG_TAM, "4800.00", "5200.00",
                14_000_000_000L, 16_000_000_000L, TrangThaiNhuCau.DA_DUYET);

        entityManager.flush();

        entityManager.createNativeQuery("UPDATE bat_dong_san SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", bdsDaXoaId)
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE nhu_cau SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", ncDaXoa.getId())
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE khach_hang SET deleted_at = NOW() WHERE id = :id")
                .setParameter("id", khDaXoa.getId())
                .executeUpdate();

        entityManager.clear();
    }

    @Test
    void shouldFilterWithToleranceScoreThresholdAndSortDescending() {
        NhuCauPhuHopBdsPageResponse page = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                staffTaiKhoanId, bdsChinhId, 0, 10, null);

        List<String> maNcs = page.danhSachNhuCau().content().stream()
                .map(item -> item.nhuCau().maNc())
                .toList();
        List<Integer> scores = page.danhSachNhuCau().content().stream()
                .map(NhuCauPhuHopBdsItemResponse::diemPhuHop)
                .toList();

        assertEquals(List.of("NC97001", "NC97002", "NC97003", "NC97004", "NC97005", "NC97006"), maNcs);
        assertEquals(List.of(100, 96, 90, 75, 71, 67), scores);
        assertEquals(6L, page.danhSachNhuCau().totalElements());
        assertEquals("BDS97001", page.batDongSan().maBds());
        assertEquals("KH97001", page.batDongSan().maKh());
    }

    @Test
    void shouldSupportLargePricesAndPaginationWithoutMaHienThiFallback() {
        NhuCauPhuHopBdsPageResponse largePricePage = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsGiaLonId, 0, 10, null);

        assertNull(largePricePage.batDongSan().maBds());
        assertEquals(1L, largePricePage.danhSachNhuCau().totalElements());
        assertEquals("NC97016", largePricePage.danhSachNhuCau().content().get(0).nhuCau().maNc());
        assertEquals(100, largePricePage.danhSachNhuCau().content().get(0).diemPhuHop());

        NhuCauPhuHopBdsPageResponse page1 = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsChinhId, 1, 2, null);
        assertEquals(6L, page1.danhSachNhuCau().totalElements());
        assertEquals(3, page1.danhSachNhuCau().totalPages());
        assertEquals(List.of("NC97003", "NC97004"),
                page1.danhSachNhuCau().content().stream().map(item -> item.nhuCau().maNc()).toList());
    }

    @Test
    void shouldReturnConflictOnSoldNotFoundOnDeletedAndForbiddenOnCustomer() {
        BusinessException soldError = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(adminTaiKhoanId, bdsDaBanId, 0, 10, null));
        assertEquals(HttpStatus.CONFLICT, soldError.getStatus());
        assertEquals("Bất động sản đã bán", soldError.getMessage());

        NhuCauPhuHopBdsPageResponse empty = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsKhongCoNhuCauId, 0, 10, null);
        assertTrue(empty.danhSachNhuCau().content().isEmpty());
        assertEquals(0L, empty.danhSachNhuCau().totalElements());

        assertThrows(NotFoundException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsDaXoaId, 0, 10, null));
        assertThrows(NotFoundException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsChuDaXoaId, 0, 10, null));

        BusinessException customerDenied = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(khachTaiKhoanId, bdsChinhId, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, customerDenied.getStatus());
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

    private KhachHang taoKhachHang(String maKh, String hoTen, String sdt) {
        KhachHang kh = new KhachHang();
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        kh.setSoDienThoai(sdt);
        kh.setLaKhMua(true);
        kh.setLaKhBan(true);
        kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        entityManager.persist(kh);
        return kh;
    }

    private BatDongSan taoBds(
            String maBds,
            KhachHang kh,
            LoaiBds loaiBds,
            ViTri viTri,
            String dienTich,
            String gia,
            TinhTrangBds tinhTrang) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(maBds);
        bds.setKhachHang(kh);
        bds.setLoaiBds(loaiBds);
        bds.setDiaChi("Số 31 đường Tố Hữu, quận Hà Đông, Hà Nội");
        bds.setViTri(viTri);
        bds.setHuong(Huong.TAY_BAC);
        bds.setDienTich(new BigDecimal(dienTich));
        bds.setGia(new BigDecimal(gia));
        bds.setTinhTrang(tinhTrang);
        bds.setNgayDang(LocalDate.of(2026, 8, 22));
        entityManager.persist(bds);
        return bds;
    }

    private NhuCau taoNhuCau(
            String maNc,
            KhachHang kh,
            LoaiBds loaiBds,
            ViTri viTri,
            String dienTichMin,
            String dienTichMax,
            Long giaMin,
            Long giaMax,
            TrangThaiNhuCau trangThai) {
        NhuCau nc = new NhuCau();
        nc.setMaNc(maNc);
        nc.setKhachHang(kh);
        nc.setLoaiBds(loaiBds);
        nc.setViTri(viTri);
        nc.setDienTichMin(new BigDecimal(dienTichMin));
        nc.setDienTichMax(new BigDecimal(dienTichMax));
        nc.setGiaMin(giaMin);
        nc.setGiaMax(giaMax);
        nc.setTrangThai(trangThai);
        entityManager.persist(nc);
        return nc;
    }
}
