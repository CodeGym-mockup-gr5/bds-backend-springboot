package com.codegym.bds_backend.khachhang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class KhachHangServiceTest {

    @Mock
    private KhachHangRepository khachHangRepository;
    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private KhachHangService khachHangService;

    @Test
    void shouldShowPhoneAndSearchByPhoneWhenAdminQueriesList() {
        Pageable pageable = PageRequest.of(0, 10);
        KhachHang kh = sampleKhachHang(12L);
        when(khachHangRepository.searchKhachHang("0912", Boolean.TRUE, null, true, pageable))
                .thenReturn(new PageImpl<>(List.of(kh), pageable, 1));

        PageResponse<KhachHangListItemResponse> result = khachHangService.findDanhSachKhachHang(
                " 0912 ", LoaiKhachHang.MUA, pageable, adminPrincipal());

        assertEquals(1, result.content().size());
        assertEquals("0912345678", result.content().get(0).soDienThoai());
        assertEquals("001234567890", result.content().get(0).soCccd());
    }

    @Test
    void shouldHidePhoneAndDisablePhoneSearchWhenNhanVienQueriesList() {
        Pageable pageable = PageRequest.of(0, 10);
        KhachHang kh = sampleKhachHang(12L);
        when(khachHangRepository.searchKhachHang("an", null, Boolean.TRUE, false, pageable))
                .thenReturn(new PageImpl<>(List.of(kh), pageable, 1));

        PageResponse<KhachHangListItemResponse> result = khachHangService.findDanhSachKhachHang(
                "an", LoaiKhachHang.BAN, pageable, nhanVienPrincipal());

        assertEquals(1, result.content().size());
        assertNull(result.content().get(0).soDienThoai());
    }

    @Test
    void shouldQueryAllTypesWhenLoaiKhIsNull() {
        Pageable pageable = PageRequest.of(0, 10);
        KhachHang kh = sampleKhachHang(12L);
        when(khachHangRepository.searchKhachHang(null, null, null, true, pageable))
                .thenReturn(new PageImpl<>(List.of(kh), pageable, 1));

        PageResponse<KhachHangListItemResponse> result = khachHangService.findDanhSachKhachHang(
                "   ", null, pageable, adminPrincipal());

        assertEquals(1, result.content().size());
        assertEquals("KH012", result.content().get(0).maKh());
    }

    @Test
    void shouldReturnDetailWithAccountAndHidePhoneForNhanVien() {
        KhachHang kh = sampleKhachHang(12L);
        TaiKhoan tk = new TaiKhoan();
        tk.setId(50L);
        tk.setTenDangNhap("kh012");
        tk.setMatKhauHash("hash");
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.of(tk));

        KhachHangResponse adminView = khachHangService.findKhachHangById(12L, adminPrincipal());
        KhachHangResponse nvView = khachHangService.findKhachHangById(12L, nhanVienPrincipal());

        assertEquals("0912345678", adminView.soDienThoai());
        assertEquals("kh012", adminView.tenDangNhap());
        assertEquals(Boolean.TRUE, adminView.daDatMatKhau());
        assertNull(nvView.soDienThoai());
        assertEquals("kh012", nvView.tenDangNhap());
    }

    @Test
    void shouldReturnDetailWithNullAccountFieldsWhenKhachHangHasNoAccount() {
        KhachHang kh = sampleKhachHang(12L);
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());

        KhachHangResponse detail = khachHangService.findKhachHangById(12L, adminPrincipal());

        assertNull(detail.taiKhoanId());
        assertNull(detail.tenDangNhap());
        assertNull(detail.daDatMatKhau());
    }

    @Test
    void shouldThrowNotFoundWhenDetailMissing() {
        when(khachHangRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> khachHangService.findKhachHangById(99L, adminPrincipal()));
    }

    private static KhachHang sampleKhachHang(Long id) {
        KhachHang kh = new KhachHang();
        kh.setId(id);
        kh.setMaKh("KH012");
        kh.setHoTen("Nguyễn Văn An");
        kh.setLaKhMua(true);
        kh.setLaKhBan(true);
        kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        kh.setSoDienThoai("0912345678");
        kh.setEmail("an@example.com");
        kh.setSoCccd("001234567890");
        return kh;
    }

    private static JwtPrincipal adminPrincipal() {
        return new JwtPrincipal(1L, "admin", List.of("ROLE_NHAN_VIEN", "ROLE_ADMIN"));
    }

    private static JwtPrincipal nhanVienPrincipal() {
        return new JwtPrincipal(2L, "nv01", List.of("ROLE_NHAN_VIEN"));
    }
}
