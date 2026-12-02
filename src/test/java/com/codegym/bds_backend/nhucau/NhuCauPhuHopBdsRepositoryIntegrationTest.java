package com.codegym.bds_backend.nhucau;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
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
    private Long chuBdsId;
    private Long bdsChinhId;
    private Long bdsKhongCoNhuCauId;
    private Long bdsDaXoaId;

    @BeforeEach
    void setUp() {
        NhanVien admin = taoNhanVien("Admin 105", "0988001101", "admin105@example.com", true);
        adminTaiKhoanId = taoTaiKhoan("tk_admin_105", admin, null).getId();

        NhanVien staff = taoNhanVien("Staff 105", "0988001102", "staff105@example.com", false);
        staffTaiKhoanId = taoTaiKhoan("tk_staff_105", staff, null).getId();

        KhachHang chuBds = taoKhachHang("KH10501", "Nguyễn Văn Minh", "0988001201");
        chuBdsId = chuBds.getId();
        khachTaiKhoanId = taoTaiKhoan("tk_kh_10501", null, chuBds).getId();

        KhachHang khMua1 = taoKhachHang("KH10502", "Trần Thị Lan", "0988001202");
        KhachHang khMua2 = taoKhachHang("KH10503", "Lê Hoàng 50% Nam", "0988001203");
        KhachHang khDaXoa = taoKhachHang("KH10504", "Phạm Đã Xóa", "0988001204");

        BatDongSan bdsChinh = taoBds("BDS10501", chuBds, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "85.00", "3200000000");
        bdsChinhId = bdsChinh.getId();

        BatDongSan bdsKhongKhop = taoBds("BDS10502", chuBds, LoaiBds.DAT, ViTri.NGOAI_O, "999.00", "99000000000");
        bdsKhongCoNhuCauId = bdsKhongKhop.getId();

        BatDongSan bdsDaXoa = taoBds("BDS10503", chuBds, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "85.00", "3200000000");
        bdsDaXoaId = bdsDaXoa.getId();

        taoNhuCau("NC10501", khMua1, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Gần trường học", TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC10502", khMua2, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "80.00", "90.00",
                null, null, "Ưu tiên mặt tiền", TrangThaiNhuCau.DA_DUYET);
        NhuCau ncDaXoa = taoNhuCau("NC10503", khMua1, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Đã xóa mềm", TrangThaiNhuCau.DA_DUYET);

        taoNhuCau("NC10504", chuBds, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Chính chủ", TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC10505", khMua1, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Chờ duyệt", TrangThaiNhuCau.CHO_DUYET);
        taoNhuCau("NC10506", khMua1, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Từ chối", TrangThaiNhuCau.TU_CHOI);
        taoNhuCau("NC10507", khMua1, LoaiBds.DAT, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Khác loại", TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC10508", khMua1, LoaiBds.NHA_O, ViTri.NGOAI_O, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Khác vị trí", TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC10509", khMua1, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "90.00", "120.00",
                3_000_000_000L, 3_500_000_000L, "Lệch diện tích", TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC10510", khMua1, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                2_000_000_000L, 2_800_000_000L, "Lệch giá", TrangThaiNhuCau.DA_DUYET);
        taoNhuCau("NC10511", khDaXoa, LoaiBds.NHA_O, ViTri.TRUNG_TAM, "70.00", "100.00",
                3_000_000_000L, 3_500_000_000L, "Khách đã xóa", TrangThaiNhuCau.DA_DUYET);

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
    void shouldMatchOnlyActiveApprovedDemandsOfOtherCustomers() {
        NhuCauPhuHopBdsPageResponse page = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                staffTaiKhoanId, bdsChinhId, null, 0, 10, null);

        List<String> maNcs = page.danhSachNhuCau().content().stream().map(NhuCauResponse::maNc).toList();
        assertEquals(List.of("NC10502", "NC10501"), maNcs);
        assertEquals(2L, page.danhSachNhuCau().totalElements());
        assertEquals("BDS10501", page.batDongSan().maBds());
        assertEquals("KH10501", page.batDongSan().maKh());
    }

    @Test
    void shouldSupportAdditionalFiltersPaginationAndWildcardEscape() {
        NhuCauPhuHopBdsFilter wildcardFilter = new NhuCauPhuHopBdsFilter(
                chuBdsId, "50%", null, null, null, null, null, null, null);
        NhuCauPhuHopBdsPageResponse wildcardPage = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsChinhId, wildcardFilter, 0, 10, null);
        assertEquals(List.of("NC10502"),
                wildcardPage.danhSachNhuCau().content().stream().map(NhuCauResponse::maNc).toList());

        NhuCauPhuHopBdsFilter priceRangeFilter = new NhuCauPhuHopBdsFilter(
                chuBdsId, null, null, null, null, null, 3_000_000_000L, 3_600_000_000L, null);
        NhuCauPhuHopBdsPageResponse priceRangePage = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsChinhId, priceRangeFilter, 0, 10, null);
        assertEquals(List.of("NC10501"),
                priceRangePage.danhSachNhuCau().content().stream().map(NhuCauResponse::maNc).toList());

        NhuCauPhuHopBdsPageResponse paged = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsChinhId, null, 1, 1, "maNc,asc");
        assertEquals(2L, paged.danhSachNhuCau().totalElements());
        assertEquals(2, paged.danhSachNhuCau().totalPages());
        assertEquals("NC10502", paged.danhSachNhuCau().content().get(0).maNc());

        NhuCauPhuHopBdsFilter adminPendingFilter = new NhuCauPhuHopBdsFilter(
                null, null, null, null, null, null, null, null, TrangThaiNhuCau.CHO_DUYET);
        NhuCauPhuHopBdsPageResponse pendingPage = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsChinhId, adminPendingFilter, 0, 10, null);
        assertEquals(List.of("NC10505"),
                pendingPage.danhSachNhuCau().content().stream().map(NhuCauResponse::maNc).toList());

        NhuCauPhuHopBdsPageResponse staffForcedApproved = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                staffTaiKhoanId, bdsChinhId, adminPendingFilter, 0, 10, null);
        assertEquals(List.of("NC10502", "NC10501"),
                staffForcedApproved.danhSachNhuCau().content().stream().map(NhuCauResponse::maNc).toList());
    }

    @Test
    void shouldHandleEmptyResultsDeletedPropertyAndCustomerRoleCleanly() {
        NhuCauPhuHopBdsPageResponse empty = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsKhongCoNhuCauId, null, 0, 10, null);
        assertTrue(empty.danhSachNhuCau().content().isEmpty());
        assertEquals(0L, empty.danhSachNhuCau().totalElements());

        assertThrows(NotFoundException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                adminTaiKhoanId, bdsDaXoaId, null, 0, 10, null));

        BusinessException customerDenied = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                        khachTaiKhoanId, bdsChinhId, null, 0, 10, null));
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
            String maBds, KhachHang kh, LoaiBds loaiBds, ViTri viTri, String dienTich, String gia) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(maBds);
        bds.setKhachHang(kh);
        bds.setLoaiBds(loaiBds);
        bds.setDiaChi("24 Nguyễn Hữu Thọ, Hải Châu, Đà Nẵng");
        bds.setViTri(viTri);
        bds.setHuong(Huong.DONG_NAM);
        bds.setDienTich(new BigDecimal(dienTich));
        bds.setGia(new BigDecimal(gia));
        bds.setTinhTrang(TinhTrangBds.CO_SAN);
        bds.setNgayDang(LocalDate.of(2026, 11, 15));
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
            String ghiChu,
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
        nc.setGhiChu(ghiChu);
        nc.setTrangThai(trangThai);
        entityManager.persist(nc);
        return nc;
    }
}
