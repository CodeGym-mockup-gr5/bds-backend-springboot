package com.codegym.bds_backend.batdongsan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangPageResponse;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class BatDongSanKhachHangServiceTest {
    private static final Long ADMIN_ACCOUNT_ID = 1L;
    private static final Long STAFF_ACCOUNT_ID = 2L;
    private static final Long CUSTOMER_12_ACCOUNT_ID = 212L;
    private static final Long CUSTOMER_12_ID = 12L;

    @Mock
    private BatDongSanKhachHangRepository batDongSanKhachHangRepository;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private BatDongSanKhachHangService batDongSanKhachHangService;

    @Test
    void shouldReturnSummaryCountsAndPhoneWhenAdminViewsCustomer() {
        KhachHang kh = taoKhachHang(CUSTOMER_12_ID, "KH012", "Nguyễn Văn Minh", "0905123456", null);
        BatDongSan bds = taoBds(45L, "BDS045", kh, TinhTrangBds.CO_SAN);

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(khachHangRepository.findById(CUSTOMER_12_ID)).thenReturn(Optional.of(kh));
        when(batDongSanKhachHangRepository.countByKhachHangIdGroupByTinhTrang(CUSTOMER_12_ID))
                .thenReturn(List.of(
                        new SoLuongBdsTheoTinhTrang(TinhTrangBds.CO_SAN, 3L),
                        new SoLuongBdsTheoTinhTrang(TinhTrangBds.DA_BAN, 2L)));
        when(batDongSanKhachHangRepository.findAll(
                ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(bds), PageRequest.of(0, 10), 1));

        BatDongSanKhachHangPageResponse result = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, null);

        assertEquals(CUSTOMER_12_ID, result.khachHang().id());
        assertEquals("KH012", result.khachHang().maKh());
        assertEquals("Nguyễn Văn Minh", result.khachHang().hoTen());
        assertEquals("0905123456", result.khachHang().soDienThoai());

        assertEquals(5L, result.thongKe().tatCa());
        assertEquals(3L, result.thongKe().coSan());
        assertEquals(2L, result.thongKe().daBan());

        assertEquals(1, result.danhSachBatDongSan().content().size());
        assertEquals("BDS045", result.danhSachBatDongSan().content().get(0).maBds());
        assertEquals("KH012", result.danhSachBatDongSan().content().get(0).maKh());
        assertEquals(new BigDecimal("37647059"), result.danhSachBatDongSan().content().get(0).giaM2());
    }

    @Test
    void shouldHidePhoneWhenNonAdminStaffViewsCustomer() {
        KhachHang kh = taoKhachHang(CUSTOMER_12_ID, "KH012", "Nguyễn Văn Minh", "0905123456", null);

        when(taiKhoanRepository.findWithChuSoHuuById(STAFF_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(STAFF_ACCOUNT_ID, false, false, null)));
        when(khachHangRepository.findById(CUSTOMER_12_ID)).thenReturn(Optional.of(kh));
        when(batDongSanKhachHangRepository.countByKhachHangIdGroupByTinhTrang(CUSTOMER_12_ID))
                .thenReturn(List.of());
        when(batDongSanKhachHangRepository.findAll(
                ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        BatDongSanKhachHangPageResponse result = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                STAFF_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, null);

        assertNull(result.khachHang().soDienThoai());
        assertEquals(0L, result.thongKe().tatCa());
        assertEquals(0L, result.thongKe().coSan());
        assertEquals(0L, result.thongKe().daBan());
    }

    @Test
    void shouldAllowCustomerOwnerToViewOwnPropertiesWithPhone() {
        KhachHang kh = taoKhachHang(CUSTOMER_12_ID, "KH012", "Nguyễn Văn Minh", "0905123456", null);
        when(taiKhoanRepository.findWithChuSoHuuById(CUSTOMER_12_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanKhachHang(CUSTOMER_12_ACCOUNT_ID, kh, false)));
        when(khachHangRepository.findById(CUSTOMER_12_ID)).thenReturn(Optional.of(kh));
        when(batDongSanKhachHangRepository.countByKhachHangIdGroupByTinhTrang(CUSTOMER_12_ID))
                .thenReturn(List.of(new SoLuongBdsTheoTinhTrang(TinhTrangBds.CO_SAN, 1L)));
        when(batDongSanKhachHangRepository.findAll(
                ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        BatDongSanKhachHangPageResponse result = batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                CUSTOMER_12_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, null);

        assertEquals("0905123456", result.khachHang().soDienThoai());
        assertEquals(1L, result.thongKe().coSan());
    }

    @Test
    void shouldThrowForbiddenWhenCustomerViewsAnotherCustomer() {
        KhachHang kh12 = taoKhachHang(CUSTOMER_12_ID, "KH012", "Nguyễn Văn Minh", "0905123456", null);
        when(taiKhoanRepository.findWithChuSoHuuById(CUSTOMER_12_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanKhachHang(CUSTOMER_12_ACCOUNT_ID, kh12, false)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        CUSTOMER_12_ACCOUNT_ID, 99L, null, null, 0, 10, null));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(khachHangRepository, never()).findById(any());
    }

    @Test
    void shouldRejectMissingInactiveOrLockedAccounts() {
        BusinessException nullUser = assertThrows(BusinessException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        null, CUSTOMER_12_ID, null, null, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, nullUser.getStatus());

        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(
                        ADMIN_ACCOUNT_ID, true, false, LocalDateTime.now())));
        BusinessException deletedOwner = assertThrows(BusinessException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, null));
        assertEquals(HttpStatus.UNAUTHORIZED, deletedOwner.getStatus());

        when(taiKhoanRepository.findWithChuSoHuuById(STAFF_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(STAFF_ACCOUNT_ID, false, true, null)));
        BusinessException locked = assertThrows(BusinessException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        STAFF_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, null));
        assertEquals(HttpStatus.FORBIDDEN, locked.getStatus());
    }

    @Test
    void shouldThrowNotFoundWhenCustomerDoesNotExist() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));
        when(khachHangRepository.findById(999L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class,
                () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                        ADMIN_ACCOUNT_ID, 999L, null, null, 0, 10, null));

        assertEquals("Không tìm thấy khách hàng", error.getMessage());
    }

    @Test
    void shouldThrowBadRequestWhenPaginationOrSortInvalid() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ACCOUNT_ID))
                .thenReturn(Optional.of(taoTaiKhoanNhanVien(ADMIN_ACCOUNT_ID, true, false, null)));

        assertThrows(BadRequestException.class, () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, -1, 10, null));
        assertThrows(BadRequestException.class, () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 0, null));
        assertThrows(BadRequestException.class, () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 101, null));
        assertThrows(BadRequestException.class, () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, "hoTen,asc"));
        assertThrows(BadRequestException.class, () -> batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                ADMIN_ACCOUNT_ID, CUSTOMER_12_ID, null, null, 0, 10, "gia,sideways"));
    }

    @Test
    void shouldEscapeLikeWildcardsSafely() {
        assertEquals("50!% off!_test!!", BatDongSanKhachHangSpecification.escapeLike("50% off_test!"));
    }

    private static KhachHang taoKhachHang(
            Long id, String maKh, String hoTen, String sdt, LocalDateTime deletedAt) {
        KhachHang kh = new KhachHang();
        kh.setId(id);
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        kh.setSoDienThoai(sdt);
        kh.setDeletedAt(deletedAt);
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

    private static TaiKhoan taoTaiKhoanKhachHang(Long taiKhoanId, KhachHang kh, boolean biKhoa) {
        TaiKhoan tk = new TaiKhoan();
        tk.setId(taiKhoanId);
        tk.setTenDangNhap("kh" + taiKhoanId);
        tk.setKhachHang(kh);
        tk.setBiKhoa(biKhoa);
        return tk;
    }

    private static BatDongSan taoBds(Long id, String maBds, KhachHang kh, TinhTrangBds tinhTrang) {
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
        bds.setTinhTrang(tinhTrang);
        bds.setGhiChu("Gần trường học");
        bds.setNgayDang(LocalDate.of(2026, 11, 15));
        return bds;
    }
}
