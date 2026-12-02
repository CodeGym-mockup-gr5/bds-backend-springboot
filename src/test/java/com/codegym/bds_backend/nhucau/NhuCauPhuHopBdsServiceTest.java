package com.codegym.bds_backend.nhucau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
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
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsFilter;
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
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class NhuCauPhuHopBdsServiceTest {
    private static final Long ADMIN_ACCOUNT_ID = 1L;
    private static final Long STAFF_ACCOUNT_ID = 2L;
    private static final Long CUSTOMER_ACCOUNT_ID = 3L;
    private static final Long BDS_ID = 45L;
    private static final Long OWNER_ID = 12L;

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
    void shouldReturnPropertySummaryAndMatchingDemandsForAdmin() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH012", "Nguyễn Văn Minh");
        BatDongSan bds = taoBds(BDS_ID, "BDS045", chuSoHuu);
        KhachHang khMua = taoKhachHang(206L, "KH206", "Vũ Văn Phúc");
        NhuCau nhuCau = taoNhuCau(401L, "NC401", khMua, TrangThaiNhuCau.DA_DUYET);

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(nhuCau), PageRequest.of(0, 10), 1));

        NhuCauPhuHopBdsPageResponse result = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, null, 0, 10, null);

        assertEquals(BDS_ID, result.batDongSan().id());
        assertEquals("BDS045", result.batDongSan().maBds());
        assertEquals(OWNER_ID, result.batDongSan().khachHangId());
        assertEquals("KH012", result.batDongSan().maKh());
        assertEquals("Nguyễn Văn Minh", result.batDongSan().tenChuSoHuu());
        assertEquals(1, result.danhSachNhuCau().totalElements());
        assertEquals("NC401", result.danhSachNhuCau().content().get(0).maNc());
        assertEquals("Vũ Văn Phúc", result.danhSachNhuCau().content().get(0).tenKhachHang());
    }

    @Test
    void shouldForceDaDuyetStatusWhenNonAdminNhanVienRequests() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH012", "Nguyễn Văn Minh");
        BatDongSan bds = taoBds(BDS_ID, "BDS045", chuSoHuu);

        when(taiKhoanRepository.findWithChuSoHuuById(STAFF_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(STAFF_ACCOUNT_ID, false, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        NhuCauPhuHopBdsFilter filter = new NhuCauPhuHopBdsFilter(
                OWNER_ID, "NC", null, null, null, null, null, null, TrangThaiNhuCau.CHO_DUYET);

        try (MockedStatic<NhuCauPhuHopBdsSpecification> spec =
                mockStatic(NhuCauPhuHopBdsSpecification.class, CALLS_REAL_METHODS)) {
            NhuCauPhuHopBdsPageResponse result = nhuCauPhuHopBdsService.findNhuCauPhuHop(
                    STAFF_ACCOUNT_ID, BDS_ID, filter, 0, 10, null);

            assertTrue(result.danhSachNhuCau().content().isEmpty());
            assertEquals(0L, result.danhSachNhuCau().totalElements());
            spec.verify(() -> NhuCauPhuHopBdsSpecification.filterNhuCauPhuHop(
                    eq(bds), eq(filter), eq(TrangThaiNhuCau.DA_DUYET)));
        }
    }

    @Test
    void shouldAllowAdminToFilterByCustomTrangThai() {
        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH012", "Nguyễn Văn Minh");
        BatDongSan bds = taoBds(BDS_ID, "BDS045", chuSoHuu);

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        NhuCauPhuHopBdsFilter filter = new NhuCauPhuHopBdsFilter(
                null, null, null, null, null, null, null, null, TrangThaiNhuCau.CHO_DUYET);

        try (MockedStatic<NhuCauPhuHopBdsSpecification> spec =
                mockStatic(NhuCauPhuHopBdsSpecification.class, CALLS_REAL_METHODS)) {
            nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, filter, 0, 10, null);

            spec.verify(() -> NhuCauPhuHopBdsSpecification.filterNhuCauPhuHop(
                    eq(bds), eq(filter), eq(TrangThaiNhuCau.CHO_DUYET)));
        }
    }

    @Test
    void shouldThrowAuthErrorsWhenCallerInvalidOrCustomer() {
        BusinessException unauth = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(null, BDS_ID, null, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, unauth.getStatus());

        when(taiKhoanRepository.findWithChuSoHuuById(99L))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(99L, true, false, LocalDateTime.now())));
        BusinessException deleted = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(99L, BDS_ID, null, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, deleted.getStatus());

        when(taiKhoanRepository.findWithChuSoHuuById(STAFF_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(STAFF_ACCOUNT_ID, false, true, null)));
        BusinessException locked = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(STAFF_ACCOUNT_ID, BDS_ID, null, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, locked.getStatus());

        KhachHang kh = taoKhachHang(OWNER_ID, "KH012", "Nguyễn Văn Minh");
        when(taiKhoanRepository.findWithChuSoHuuById(CUSTOMER_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanKhachHang(CUSTOMER_ACCOUNT_ID, kh)));
        BusinessException customer = assertThrows(BusinessException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(CUSTOMER_ACCOUNT_ID, BDS_ID, null, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, customer.getStatus());

        verify(batDongSanRepository, never()).findById(any());
    }

    @Test
    void shouldThrowNotFoundWhenPropertyOrOwnerMissingOrMismatch() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(batDongSanRepository.findById(999L)).thenReturn(Optional.empty());

        NotFoundException missingBds = assertThrows(NotFoundException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, 999L, null, 0, 10, null));
        assertEquals("Không tìm thấy bất động sản", missingBds.getMessage());

        KhachHang chuSoHuu = taoKhachHang(OWNER_ID, "KH012", "Nguyễn Văn Minh");
        BatDongSan bds = taoBds(BDS_ID, "BDS045", chuSoHuu);
        when(batDongSanRepository.findById(BDS_ID)).thenReturn(Optional.of(bds));
        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(ADMIN_ACCOUNT_ID, BDS_ID, null, 0, 10, null));

        when(khachHangRepository.findById(OWNER_ID)).thenReturn(Optional.of(chuSoHuu));
        NhuCauPhuHopBdsFilter mismatchFilter = new NhuCauPhuHopBdsFilter(
                999L, null, null, null, null, null, null, null, null);
        NotFoundException mismatch = assertThrows(NotFoundException.class,
                () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                        ADMIN_ACCOUNT_ID, BDS_ID, mismatchFilter, 0, 10, null));
        assertEquals("Không tìm thấy bất động sản của khách hàng", mismatch.getMessage());
    }

    @Test
    void shouldThrowBadRequestWhenPaginationSortOrFilterInvalid() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));

        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, null, -1, 10, null));
        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, null, 0, 0, null));
        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, null, 0, 101, null));
        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, null, 0, 10, "unknown,asc"));
        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, null, 0, 10, "giaMin,up"));

        NhuCauPhuHopBdsFilter badArea = new NhuCauPhuHopBdsFilter(
                null, null, null, null, new BigDecimal("100"), new BigDecimal("80"), null, null, null);
        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, badArea, 0, 10, null));

        NhuCauPhuHopBdsFilter badPrice = new NhuCauPhuHopBdsFilter(
                null, null, null, null, null, null, 5_000_000_000L, 3_000_000_000L, null);
        assertThrows(BadRequestException.class, () -> nhuCauPhuHopBdsService.findNhuCauPhuHop(
                ADMIN_ACCOUNT_ID, BDS_ID, badPrice, 0, 10, null));
    }

    @Test
    void shouldEscapeLikeWildcardsSafely() {
        assertEquals("50!% off!_test!!", NhuCauPhuHopBdsSpecification.escapeLike("50% off_test!"));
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

    private static BatDongSan taoBds(Long id, String maBds, KhachHang kh) {
        BatDongSan bds = new BatDongSan();
        bds.setId(id);
        bds.setMaBds(maBds);
        bds.setKhachHang(kh);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi("24 Nguyễn Hữu Thọ, Hải Châu, Đà Nẵng");
        bds.setViTri(ViTri.TRUNG_TAM);
        bds.setHuong(Huong.DONG_NAM);
        bds.setDienTich(new BigDecimal("85.00"));
        bds.setGia(new BigDecimal("3200000000"));
        bds.setTinhTrang(TinhTrangBds.CO_SAN);
        bds.setNgayDang(LocalDate.of(2026, 11, 15));
        return bds;
    }

    private static NhuCau taoNhuCau(Long id, String maNc, KhachHang kh, TrangThaiNhuCau trangThai) {
        NhuCau nc = new NhuCau();
        nc.setId(id);
        nc.setMaNc(maNc);
        nc.setKhachHang(kh);
        nc.setLoaiBds(LoaiBds.NHA_O);
        nc.setViTri(ViTri.TRUNG_TAM);
        nc.setDienTichMin(new BigDecimal("70"));
        nc.setDienTichMax(new BigDecimal("100"));
        nc.setGiaMin(3_000_000_000L);
        nc.setGiaMax(3_500_000_000L);
        nc.setTrangThai(trangThai);
        return nc;
    }
}
