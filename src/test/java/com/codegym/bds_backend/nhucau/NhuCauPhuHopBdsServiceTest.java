package com.codegym.bds_backend.nhucau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.goiy.TieuChiGoiY;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class NhuCauPhuHopBdsServiceTest {
    private static final Long ADMIN_ACCOUNT_ID = 1L;
    private static final Long STAFF_ACCOUNT_ID = 2L;
    private static final Long CUSTOMER_ACCOUNT_ID = 3L;
    private static final Long BDS_ID = 306L;
    private static final Long OWNER_ID = 201L;

    @Mock
    private BatDongSanRepository batDongSanRepository;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private NhuCauRepository nhuCauRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private NhuCauPhuHopBdsService nhuCauPhuHopBdsService;

    @Test
    void shouldScoreFilterThresholdAndSortMatchingDemandsDescending() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH201", "Nguyễn Văn An");
        BatDongSan bds = taoBds(BDS_ID, "BDS306", chuSoHuu, TinhTrangBds.CO_SAN,
                LoaiBds.NHA_O, ViTri.NGOAI_O, "90.00", "2700000000");

        KhachHang kh1 = taoKhachHang(202L, "KH202", "Trần Thị Bình");
        KhachHang kh2 = taoKhachHang(203L, "KH203", "Lê Minh Châu");
        KhachHang kh3 = taoKhachHang(204L, "KH204", "Phạm Quốc Dũng");
        KhachHang kh4 = taoKhachHang(205L, "KH205", "Hoàng Thị Em");

        NhuCau nc96 = taoNhuCau(1503L, "NC1503", kh1, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "80", "120", 3_500_000_000L, 4_500_000_000L);
        NhuCau nc100 = taoNhuCau(1504L, "NC1504", kh2, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "80", "100", 2_500_000_000L, 3_000_000_000L);
        NhuCau ncDuoi60 = taoNhuCau(1505L, "NC1505", kh3, LoaiBds.NHA_O, ViTri.TRUNG_TAM,
                "80", "100", 2_000_000_000L, 2_400_000_000L);
        NhuCau ncNullDienTich = taoNhuCau(1506L, "NC1506", kh4, LoaiBds.NHA_O, ViTri.NGOAI_O,
                null, null, null, null);

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any()))
                .thenReturn(List.of(nc96, ncDuoi60, ncNullDienTich, nc100));

        NhuCauPhuHopBdsPageResponse result = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, 0, 10, null);

        assertEquals(BDS_ID, result.batDongSan().id());
        assertEquals("BDS306", result.batDongSan().maBds());
        assertEquals("KH201", result.batDongSan().maKh());
        assertEquals(2L, result.danhSachNhuCau().totalElements());
        assertEquals(2, result.danhSachNhuCau().content().size());

        assertEquals("NC1504", result.danhSachNhuCau().content().get(0).nhuCau().maNc());
        assertEquals(100, result.danhSachNhuCau().content().get(0).diemPhuHop());
        assertEquals(3, result.danhSachNhuCau().content().get(0).lyDo().size());

        assertEquals("NC1503", result.danhSachNhuCau().content().get(1).nhuCau().maNc());
        assertEquals(96, result.danhSachNhuCau().content().get(1).diemPhuHop());
        assertEquals(TieuChiGoiY.GIA, result.danhSachNhuCau().content().get(1).lyDo().get(0).tieuChi());
        assertEquals(36, result.danhSachNhuCau().content().get(1).lyDo().get(0).diem());
    }

    @Test
    void shouldNotUseMaHienThiFallbackWhenCodesAreNull() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, null, "Nguyễn Văn An");
        BatDongSan bds = taoBds(BDS_ID, null, chuSoHuu, TinhTrangBds.CO_SAN,
                LoaiBds.NHA_O, ViTri.NGOAI_O, "90.00", "2700000000");

        when(taiKhoanRepository.findWithChuSoHuuById(STAFF_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(STAFF_ACCOUNT_ID, false, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any()))
                .thenReturn(List.of());

        NhuCauPhuHopBdsPageResponse result = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                STAFF_ACCOUNT_ID, BDS_ID, 0, 10, null);

        assertNull(result.batDongSan().maBds());
        assertNull(result.batDongSan().maKh());
        assertTrue(result.danhSachNhuCau().content().isEmpty());
    }

    @Test
    void shouldThrowConflictWhenPropertyAlreadySold() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH201", "Nguyễn Văn An");
        BatDongSan bdsDaBan = taoBds(BDS_ID, "BDS306", chuSoHuu, TinhTrangBds.DA_BAN,
                LoaiBds.NHA_O, ViTri.NGOAI_O, "90.00", "2700000000");

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bdsDaBan));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));

        BusinessException error = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, 0, 10, null));

        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        assertEquals("Bất động sản đã bán", error.getMessage());
        verify(nhuCauRepository, never()).findAll(ArgumentMatchers.<Specification<NhuCau>>any());
    }

    @Test
    void shouldPaginateAndSortByCustomFieldSafely() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH201", "Nguyễn Văn An");
        BatDongSan bds = taoBds(BDS_ID, "BDS306", chuSoHuu, TinhTrangBds.CO_SAN,
                LoaiBds.NHA_O, ViTri.NGOAI_O, "90.00", "2700000000");
        KhachHang kh1 = taoKhachHang(202L, "KH202", "Trần Thị Bình");
        NhuCau nc96 = taoNhuCau(1503L, "NC1503", kh1, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "80", "120", 3_500_000_000L, 4_500_000_000L);
        NhuCau nc100 = taoNhuCau(1504L, "NC1504", kh1, LoaiBds.NHA_O, ViTri.NGOAI_O,
                "80", "100", 2_500_000_000L, 3_000_000_000L);

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any()))
                .thenReturn(List.of(nc100, nc96));

        NhuCauPhuHopBdsPageResponse page1 = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, 1, 1, "diemPhuHop,asc");

        assertEquals(2L, page1.danhSachNhuCau().totalElements());
        assertEquals(2, page1.danhSachNhuCau().totalPages());
        assertEquals(1, page1.danhSachNhuCau().content().size());
        assertEquals("NC1504", page1.danhSachNhuCau().content().get(0).nhuCau().maNc());

        NhuCauPhuHopBdsPageResponse emptyPage = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, 5, 10, null);
        assertTrue(emptyPage.danhSachNhuCau().content().isEmpty());
        assertEquals(2L, emptyPage.danhSachNhuCau().totalElements());
    }

    @Test
    void shouldThrowAuthErrorsWhenCallerInvalidOrCustomer() {
        BusinessException unauth = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(null, BDS_ID, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, unauth.getStatus());

        when(taiKhoanRepository.findWithChuSoHuuById(99L))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(99L, true, false, LocalDateTime.now())));
        BusinessException deleted = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(99L, BDS_ID, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, deleted.getStatus());

        when(taiKhoanRepository.findWithChuSoHuuById(STAFF_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(STAFF_ACCOUNT_ID, false, true, null)));
        BusinessException locked = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(STAFF_ACCOUNT_ID, BDS_ID, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, locked.getStatus());

        KhachHang kh = taoKhachHang(OWNER_ID, "KH201", "Nguyễn Văn An");
        when(taiKhoanRepository.findWithChuSoHuuById(CUSTOMER_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanKhachHang(CUSTOMER_ACCOUNT_ID, kh)));
        BusinessException customer = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(CUSTOMER_ACCOUNT_ID, BDS_ID, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, customer.getStatus());

        verify(batDongSanRepository, never()).findById(any());
    }

    @Test
    void shouldThrowNotFoundWhenPropertyOrOwnerMissing() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(999L)).thenReturn(Optional.empty());

        NotFoundException missingBds = assertThrows(NotFoundException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, 999L, 0, 10, null));
        assertEquals("Không tìm thấy bất động sản", missingBds.getMessage());

        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH201", "Nguyễn Văn An");
        BatDongSan bds = taoBds(BDS_ID, "BDS306", chuSoHuu, TinhTrangBds.CO_SAN,
                LoaiBds.NHA_O, ViTri.NGOAI_O, "90.00", "2700000000");
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, 0, 10, null));
    }

    @Test
    void shouldThrowBadRequestWhenPaginationOrSortInvalid() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));

        assertThrows(BadRequestException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, -1, 10, null));
        assertThrows(BadRequestException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, 0, 0, null));
        assertThrows(BadRequestException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, 0, 101, null));
        assertThrows(BadRequestException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, 0, 10, "unknown,asc"));
        assertThrows(BadRequestException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, 0, 10, "diemPhuHop,up"));
    }

    private static KhachHang taoKhachHang(Long id, String maKh, String hoTen) {
        KhachHang kh = new KhachHang();
        kh.setId(id);
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        return kh;
    }

    private static TaiKhoan taoTaiKhoanNhanVien(
            Long taiKhoanId, boolean laAdmin, boolean biKhoa, LocalDateTime deletedAt) {
        NhanVien nv = new NhanVien();
        nv.setId(100L + taiKhoanId);
        nv.setLaAdmin(laAdmin);
        nv.setDeletedAt(deletedAt);
        TaiKhoan tk = new TaiKhoan();
        tk.setId(taiKhoanId);
        tk.setTenDangNhap("nv" + taiKhoanId);
        tk.setNhanVien(nv);
        tk.setBiKhoa(biKhoa);
        return tk;
    }

    private static TaiKhoan taoTaiKhoanKhachHang(Long taiKhoanId, KhachHang kh) {
        TaiKhoan tk = new TaiKhoan();
        tk.setId(taiKhoanId);
        tk.setTenDangNhap("kh" + taiKhoanId);
        tk.setKhachHang(kh);
        return tk;
    }

    private static BatDongSan taoBds(
            Long id,
            String maBds,
            KhachHang kh,
            TinhTrangBds tinhTrang,
            LoaiBds loaiBds,
            ViTri viTri,
            String dienTich,
            String gia) {
        BatDongSan bds = new BatDongSan();
        bds.setId(id);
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
        return bds;
    }

    private static NhuCau taoNhuCau(
            Long id,
            String maNc,
            KhachHang kh,
            LoaiBds loaiBds,
            ViTri viTri,
            String dienTichMin,
            String dienTichMax,
            Long giaMin,
            Long giaMax) {
        NhuCau nc = new NhuCau();
        nc.setId(id);
        nc.setMaNc(maNc);
        nc.setKhachHang(kh);
        nc.setLoaiBds(loaiBds);
        nc.setViTri(viTri);
        nc.setDienTichMin(dienTichMin == null ? null : new BigDecimal(dienTichMin));
        nc.setDienTichMax(dienTichMax == null ? null : new BigDecimal(dienTichMax));
        nc.setGiaMin(giaMin);
        nc.setGiaMax(giaMax);
        nc.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        return nc;
    }
}
