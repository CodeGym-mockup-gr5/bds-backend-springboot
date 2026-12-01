package com.codegym.bds_backend.khachhang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import java.time.LocalDateTime;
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
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class KhachHangServiceTest {

    @Mock
    private KhachHangRepository khachHangRepository;
    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private KhachHangService khachHangService;

    @Test
    void shouldReturnListWithPhoneAndEmailForAdminAndNhanVien() {
        Pageable pageable = PageRequest.of(0, 10);
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(nhanVienTaiKhoan(2L, false)));
        when(khachHangRepository.searchKhachHang("0912", Boolean.TRUE, null, pageable))
                .thenReturn(new PageImpl<>(List.of(kh), pageable, 1));

        PageResponse<KhachHangListItemResponse> result = khachHangService.findDanhSachKhachHang(
                " 0912 ", LoaiKhachHang.MUA, pageable, nhanVienPrincipal());

        assertEquals(1, result.content().size());
        assertEquals("0912345678", result.content().get(0).soDienThoai());
        assertEquals("an@example.com", result.content().get(0).email());
    }

    @Test
    void shouldEscapeLikeWildcardsInKeyword() {
        Pageable pageable = PageRequest.of(0, 10);
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.searchKhachHang("an\\%\\_\\\\test", null, Boolean.TRUE, pageable))
                .thenReturn(new PageImpl<>(List.of(kh), pageable, 1));

        PageResponse<KhachHangListItemResponse> result = khachHangService.findDanhSachKhachHang(
                " an%_\\test ", LoaiKhachHang.BAN, pageable, adminPrincipal());

        assertEquals(1, result.content().size());
    }

    @Test
    void shouldQueryAllTypesWhenLoaiKhIsNull() {
        Pageable pageable = PageRequest.of(0, 10);
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.searchKhachHang(null, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(kh), pageable, 1));

        PageResponse<KhachHangListItemResponse> result = khachHangService.findDanhSachKhachHang(
                "   ", null, pageable, adminPrincipal());

        assertEquals(1, result.content().size());
        assertEquals("KH012", result.content().get(0).maKh());
    }

    @Test
    void shouldReturnDetailWithCccdOnlyForAdminFromDb() {
        KhachHang kh = sampleKhachHang(12L);
        TaiKhoan tk = new TaiKhoan();
        tk.setId(50L);
        tk.setTenDangNhap("kh012");
        tk.setMatKhauHash("hash");
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(nhanVienTaiKhoan(2L, false)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.of(tk));

        KhachHangResponse adminView = khachHangService.findKhachHangById(12L, adminPrincipal());
        // Ngay cả khi JWT còn ROLE_ADMIN nhưng DB đã hạ quyền laAdmin=false thì vẫn ẩn CCCD
        JwtPrincipal demotedPrincipal = new JwtPrincipal(2L, "nv01", List.of("ROLE_NHAN_VIEN", "ROLE_ADMIN"));
        KhachHangResponse nvView = khachHangService.findKhachHangById(12L, demotedPrincipal);

        assertEquals("0912345678", adminView.soDienThoai());
        assertEquals("an@example.com", adminView.email());
        assertEquals("001234567890", adminView.soCccd());
        assertEquals("kh012", adminView.tenDangNhap());
        assertEquals(Boolean.TRUE, adminView.daDatMatKhau());

        assertEquals("0912345678", nvView.soDienThoai());
        assertEquals("an@example.com", nvView.email());
        assertNull(nvView.soCccd());
        assertEquals("kh012", nvView.tenDangNhap());
    }

    @Test
    void shouldRejectSoftDeletedNhanVienAccount() {
        TaiKhoan deletedTk = nhanVienTaiKhoan(2L, false);
        deletedTk.getNhanVien().setDeletedAt(LocalDateTime.now());
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(deletedTk));

        assertThrows(NotFoundException.class, () -> khachHangService.findDanhSachKhachHang(
                null, null, PageRequest.of(0, 10), nhanVienPrincipal()));
    }

    @Test
    void shouldRejectLockedAccount() {
        TaiKhoan lockedTk = nhanVienTaiKhoan(2L, false);
        lockedTk.setBiKhoa(true);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(lockedTk));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.findKhachHangById(12L, nhanVienPrincipal()));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void shouldReturnDetailWithNullAccountFieldsWhenKhachHangHasNoAccount() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());

        KhachHangResponse detail = khachHangService.findKhachHangById(12L, adminPrincipal());

        assertNull(detail.taiKhoanId());
        assertNull(detail.tenDangNhap());
        assertNull(detail.daDatMatKhau());
    }

    @Test
    void shouldThrowNotFoundWhenDetailMissing() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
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

    private static TaiKhoan nhanVienTaiKhoan(Long id, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setId(id);
        nv.setLaAdmin(laAdmin);
        TaiKhoan tk = new TaiKhoan();
        tk.setId(id);
        tk.setNhanVien(nv);
        return tk;
    }

    private static JwtPrincipal adminPrincipal() {
        return new JwtPrincipal(1L, "admin", List.of("ROLE_NHAN_VIEN", "ROLE_ADMIN"));
    }

    private static JwtPrincipal nhanVienPrincipal() {
        return new JwtPrincipal(2L, "nv01", List.of("ROLE_NHAN_VIEN"));
    }
}
