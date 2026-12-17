package com.codegym.bds_backend.khachhang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.auth.TaiKhoanService;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.GiaoDichRepository;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.khachhang.dto.CreateKhachHangRequest;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import com.codegym.bds_backend.khachhang.dto.UpdateKhachHangRequest;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class KhachHangServiceTest {

    @Mock
    private KhachHangRepository khachHangRepository;
    @Mock
    private NhanVienRepository nhanVienRepository;
    @Mock
    private TaiKhoanRepository taiKhoanRepository;
    @Mock
    private TaiKhoanService taiKhoanService;
    @Mock
    private GiaoDichRepository giaoDichRepository;
    @Mock
    private NhuCauRepository nhuCauRepository;
    @Mock
    private BatDongSanRepository batDongSanRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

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

    @Test
    void shouldCreateKhachHangWithoutAccountWhenTenDangNhapBlank() {
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", true, false, LocalDate.of(1995, 5, 20), GioiTinh.NAM,
                "Hà Nội", "0912345678", "an@example.com", "001234567890", "   ");
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.existsByEmailIgnoreCase("an@example.com")).thenReturn(false);
        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("an@example.com")).thenReturn(false);
        when(khachHangRepository.countAllSoCccdIncludingDeleted("001234567890")).thenReturn(0L);
        when(khachHangRepository.saveAndFlush(any(KhachHang.class))).thenAnswer(inv -> {
            KhachHang saved = inv.getArgument(0);
            saved.setId(15L);
            return saved;
        });

        KhachHangResponse res = khachHangService.createKhachHang(req, adminPrincipal());

        assertEquals("KH015", res.maKh());
        assertEquals(TrangThaiDuyet.DA_DUYET, res.trangThaiDuyet());
        assertEquals("001234567890", res.soCccd());
        assertNull(res.tenDangNhap());
        verify(taiKhoanService, never()).createTaiKhoanChoKhachHang(any(), any());
    }

    @Test
    void shouldCreateKhachHangAndInviteAccountWhenTenDangNhapProvided() {
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", false, true, LocalDate.of(1995, 5, 20), GioiTinh.NAM,
                "Hà Nội", "0912345678", "an@example.com", "001234567890", "kh_an01");
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(nhanVienTaiKhoan(2L, false)));
        when(taiKhoanRepository.existsByTenDangNhap("kh_an01")).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("an@example.com")).thenReturn(false);
        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("an@example.com")).thenReturn(false);
        when(khachHangRepository.countAllSoCccdIncludingDeleted("001234567890")).thenReturn(0L);
        when(khachHangRepository.saveAndFlush(any(KhachHang.class))).thenAnswer(inv -> {
            KhachHang saved = inv.getArgument(0);
            saved.setId(16L);
            return saved;
        });
        TaiKhoan tk = new TaiKhoan();
        tk.setId(88L);
        tk.setTenDangNhap("kh_an01");
        when(taiKhoanService.createTaiKhoanChoKhachHang(any(KhachHang.class), eq("kh_an01"))).thenReturn(tk);

        KhachHangResponse res = khachHangService.createKhachHang(req, nhanVienPrincipal());

        assertEquals("KH016", res.maKh());
        assertEquals(TrangThaiDuyet.DA_DUYET, res.trangThaiDuyet());
        assertTrue(res.laKhBan());
        assertEquals("kh_an01", res.tenDangNhap());
        assertEquals(Boolean.FALSE, res.daDatMatKhau());
        assertEquals("0912345678", res.soDienThoai());
        assertEquals("an@example.com", res.email());
        assertNull(res.soCccd());
        verify(taiKhoanService).createTaiKhoanChoKhachHang(any(KhachHang.class), eq("kh_an01"));
    }

    @Test
    void shouldThrowBadRequestWhenTenDangNhapProvidedWithoutEmail() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", null, null, "kh_an01");

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.createKhachHang(req, adminPrincipal()));

        assertEquals("email", ex.getErrors().get(0).field());
    }

    @Test
    void shouldThrowBadRequestWhenNoLoaiKhachHangSelected() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", false, false, null, null, null, "0912345678", null, null, null);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.createKhachHang(req, adminPrincipal()));

        assertEquals("laKhMua", ex.getErrors().get(0).field());
    }

    @Test
    void shouldThrowConflictWhenSoCccdAlreadyExistsIncludingDeleted() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", null, "001234567890", null);
        when(khachHangRepository.countAllSoCccdIncludingDeleted("001234567890")).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.createKhachHang(req, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("soCccd", ex.getErrors().get(0).field());
    }

    @Test
    void shouldThrowBadRequestWhenCreatingSellerWithoutSoCccd() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", false, true, null, null, null, "0912345678", null, null, null);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.createKhachHang(req, adminPrincipal()));

        assertEquals("soCccd", ex.getErrors().get(0).field());
        assertEquals("Khách bán cần có số CCCD", ex.getErrors().get(0).message());
    }

    @Test
    void shouldAllowCreatingBuyerOnlyWithoutSoCccd() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.saveAndFlush(any(KhachHang.class))).thenAnswer(inv -> {
            KhachHang saved = inv.getArgument(0);
            saved.setId(20L);
            return saved;
        });
        CreateKhachHangRequest req = new CreateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", null, "   ", null);

        KhachHangResponse res = khachHangService.createKhachHang(req, adminPrincipal());

        assertEquals("KH020", res.maKh());
        assertNull(res.soCccd());
    }

    @Test
    void shouldUpdateKhachHangIncludingSoCccdAndApproveWhenEnablingSeller() {
        KhachHang kh = sampleKhachHang(12L);
        kh.setLaKhBan(false);
        kh.setTrangThaiDuyet(TrangThaiDuyet.CHO_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.existsByEmailIgnoreCaseAndIdNot("moi@example.com", 12L)).thenReturn(false);
        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("moi@example.com")).thenReturn(false);
        when(khachHangRepository.countSoCccdIncludingDeleted("009999999999", 12L)).thenReturn(0L);
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn Bình", true, true, LocalDate.of(1990, 1, 1), GioiTinh.NAM,
                "Đà Nẵng", "0988777666", "moi@example.com", "009999999999");

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertEquals("Nguyễn Văn Bình", res.hoTen());
        assertEquals("0988777666", res.soDienThoai());
        assertEquals("moi@example.com", res.email());
        assertEquals("009999999999", res.soCccd());
        assertEquals(TrangThaiDuyet.DA_DUYET, res.trangThaiDuyet());
    }

    @Test
    void shouldAllowClearingSoCccdWhenUpdatingBuyerOnly() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", "an@example.com", null);

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertNull(res.soCccd());
    }

    @Test
    void shouldThrowBadRequestWhenClearingSoCccdForSellerOnUpdate() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", false, true, null, null, null, "0912345678", "an@example.com", null);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals("soCccd", ex.getErrors().get(0).field());
        assertEquals("Khách bán cần có số CCCD", ex.getErrors().get(0).message());
    }

    @Test
    void shouldAllowSettingSoCccdOnceWhenUpdatingKhachHangWithoutSoCccd() {
        KhachHang kh = sampleKhachHang(12L);
        kh.setLaKhBan(false);
        kh.setSoCccd(null);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.countSoCccdIncludingDeleted("009988776655", 12L)).thenReturn(0L);
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, true, null, null, null, "0912345678", "an@example.com", "009988776655");

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertEquals("009988776655", res.soCccd());
        assertTrue(res.laKhBan());
        assertEquals(TrangThaiDuyet.DA_DUYET, res.trangThaiDuyet());
    }

    @Test
    void shouldThrowConflictWhenSettingDuplicateSoCccdOnUpdate() {
        KhachHang kh = sampleKhachHang(12L);
        kh.setSoCccd(null);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.countSoCccdIncludingDeleted("009988776655", 12L)).thenReturn(1L);

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, true, null, null, null, "0912345678", "an@example.com", "009988776655");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("soCccd", ex.getErrors().get(0).field());
    }

    @Test
    void shouldThrowBadRequestWhenEnablingSellerWithoutSoCccdOnUpdate() {
        KhachHang kh = sampleKhachHang(12L);
        kh.setLaKhBan(false);
        kh.setSoCccd(null);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, true, null, null, null, "0912345678", "an@example.com", null);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals("soCccd", ex.getErrors().get(0).field());
        assertEquals("Khách bán cần có số CCCD", ex.getErrors().get(0).message());
    }

    @Test
    void shouldRejectClearingEmailWhenKhachHangHasAccount() {
        KhachHang kh = sampleKhachHang(12L);
        TaiKhoan tk = new TaiKhoan();
        tk.setId(50L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.of(tk));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", null, null);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals("email", ex.getErrors().get(0).field());
    }

    @Test
    void shouldThrowConflictWhenRemovingKhachMuaWithRemainingNhuCau() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(nhuCauRepository.countByKhachHangId(12L)).thenReturn(2L);

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Tên Khác", false, true, null, null, null, "0999888777", "an@example.com", "001234567890");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("laKhMua", ex.getErrors().get(0).field());
        assertEquals("Khách còn 2 nhu cầu, không thể bỏ loại Khách mua", ex.getErrors().get(0).message());
        assertTrue(kh.isLaKhMua());
        assertEquals("Nguyễn Văn An", kh.getHoTen());
        assertEquals("0912345678", kh.getSoDienThoai());
        verify(khachHangRepository, never()).save(any(KhachHang.class));
    }

    @Test
    void shouldAllowRemovingKhachMuaWhenNoNhuCauRemains() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(nhuCauRepository.countByKhachHangId(12L)).thenReturn(0L);
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", false, true, null, null, null, "0912345678", "an@example.com", "001234567890");

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertFalse(res.laKhMua());
        assertTrue(res.laKhBan());
        verify(batDongSanRepository, never()).countByKhachHangIdAndTinhTrang(any(), any());
    }

    @Test
    void shouldThrowConflictWhenRemovingKhachBanWithCoSanBatDongSan() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(batDongSanRepository.countByKhachHangIdAndTinhTrang(12L, TinhTrangBds.CO_SAN)).thenReturn(3L);

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", "an@example.com", null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("laKhBan", ex.getErrors().get(0).field());
        assertEquals("Khách còn 3 BĐS đang bán, không thể bỏ loại Khách bán", ex.getErrors().get(0).message());
        assertTrue(kh.isLaKhBan());
        assertEquals("001234567890", kh.getSoCccd());
        verify(nhuCauRepository, never()).countByKhachHangId(any());
        verify(khachHangRepository, never()).save(any(KhachHang.class));
    }

    @Test
    void shouldAllowRemovingKhachBanWhenOnlyDaBanBatDongSanRemains() {
        KhachHang kh = sampleKhachHang(12L);
        kh.setTrangThaiDuyet(TrangThaiDuyet.CHO_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(batDongSanRepository.countByKhachHangIdAndTinhTrang(12L, TinhTrangBds.CO_SAN)).thenReturn(0L);
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", "an@example.com", null);

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertFalse(res.laKhBan());
        assertTrue(res.laKhMua());
        assertEquals(TrangThaiDuyet.DA_DUYET, res.trangThaiDuyet());
        assertNull(res.lyDoTuChoi());
        verify(batDongSanRepository, never()).countByKhachHangIdAndTinhTrang(12L, TinhTrangBds.DA_BAN);
    }

    @Test
    void shouldResetTuChoiToDaDuyetWhenRemovingKhachBan() {
        KhachHang kh = sampleKhachHang(12L);
        kh.setTrangThaiDuyet(TrangThaiDuyet.TU_CHOI);
        kh.setLyDoTuChoi("Giấy tờ không hợp lệ");
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(batDongSanRepository.countByKhachHangIdAndTinhTrang(12L, TinhTrangBds.CO_SAN)).thenReturn(0L);
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", "an@example.com", null);

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertFalse(res.laKhBan());
        assertEquals(TrangThaiDuyet.DA_DUYET, res.trangThaiDuyet());
        assertNull(res.lyDoTuChoi());
        assertNull(kh.getLyDoTuChoi());
    }

    @Test
    void shouldThrowBadRequestWhenRemovingBothLoaiKhachHangOnUpdate() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", false, false, null, null, null, "0912345678", "an@example.com", null);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> khachHangService.updateKhachHang(12L, req, adminPrincipal()));

        assertEquals("laKhMua", ex.getErrors().get(0).field());
        assertEquals("Vui lòng chọn ít nhất một loại khách hàng", ex.getErrors().get(0).message());
        verify(khachHangRepository, never()).findById(any());
        verify(nhuCauRepository, never()).countByKhachHangId(any());
        verify(batDongSanRepository, never()).countByKhachHangIdAndTinhTrang(any(), any());
    }

    @Test
    void shouldNotCountDuLieuWhenKeepingBothLoaiKhachHang() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(taiKhoanRepository.findByKhachHangId(12L)).thenReturn(Optional.empty());
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Trần Thị Bình", true, true, null, null, "Huế", "0977111222", "an@example.com", "001234567890");

        KhachHangResponse res = khachHangService.updateKhachHang(12L, req, adminPrincipal());

        assertEquals("Trần Thị Bình", res.hoTen());
        assertEquals("0977111222", res.soDienThoai());
        assertEquals("Huế", res.diaChi());
        verify(nhuCauRepository, never()).countByKhachHangId(any());
        verify(batDongSanRepository, never()).countByKhachHangIdAndTinhTrang(any(), any());
    }

    @Test
    void shouldSoftDeleteKhachHangAndCascadeNhuCauAndCoSanBdsWhenNoActiveGiaoDich() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(giaoDichRepository.existsByKhachHangAndTinhTrang(12L, TinhTrangGiaoDich.DANG_XU_LY)).thenReturn(false);
        when(giaoDichRepository.existsByKhachHangId(12L)).thenReturn(false);
        when(batDongSanRepository.existsByKhachHangIdAndTinhTrang(12L, TinhTrangBds.DA_BAN)).thenReturn(false);

        khachHangService.deleteKhachHang(12L, adminPrincipal());

        verify(khachHangRepository).delete(kh);
        verify(nhuCauRepository).softDeleteByKhachHangId(eq(12L), any(LocalDateTime.class));
        verify(batDongSanRepository).softDeleteByKhachHangIdAndTinhTrang(
                eq(12L), eq(TinhTrangBds.CO_SAN), any(LocalDateTime.class));
        verify(batDongSanRepository, never()).softDeleteByKhachHangIdAndTinhTrang(
                eq(12L), eq(TinhTrangBds.DA_BAN), any(LocalDateTime.class));
    }

    @Test
    void shouldThrowConflictWhenDeletingKhachHangWithDangXuLyGiaoDich() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(giaoDichRepository.existsByKhachHangAndTinhTrang(12L, TinhTrangGiaoDich.DANG_XU_LY)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.deleteKhachHang(12L, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("Khách hàng đang có giao dịch, không thể xóa", ex.getMessage());
        verify(khachHangRepository, never()).delete(any());
        verify(nhuCauRepository, never()).softDeleteByKhachHangId(any(), any());
        verify(batDongSanRepository, never()).softDeleteByKhachHangIdAndTinhTrang(any(), any(), any());
    }

    @Test
    void shouldThrowConflictWhenDeletingKhachHangWithHistoricalGiaoDich() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(giaoDichRepository.existsByKhachHangAndTinhTrang(12L, TinhTrangGiaoDich.DANG_XU_LY)).thenReturn(false);
        when(giaoDichRepository.existsByKhachHangId(12L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.deleteKhachHang(12L, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("Khách hàng đã có lịch sử giao dịch, không thể xóa", ex.getMessage());
        verify(khachHangRepository, never()).delete(any());
        verify(nhuCauRepository, never()).softDeleteByKhachHangId(any(), any());
        verify(batDongSanRepository, never()).softDeleteByKhachHangIdAndTinhTrang(any(), any(), any());
    }

    @Test
    void shouldThrowConflictWhenDeletingKhachHangWithDaBanBatDongSan() {
        KhachHang kh = sampleKhachHang(12L);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(12L)).thenReturn(Optional.of(kh));
        when(giaoDichRepository.existsByKhachHangAndTinhTrang(12L, TinhTrangGiaoDich.DANG_XU_LY)).thenReturn(false);
        when(giaoDichRepository.existsByKhachHangId(12L)).thenReturn(false);
        when(batDongSanRepository.existsByKhachHangIdAndTinhTrang(12L, TinhTrangBds.DA_BAN)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> khachHangService.deleteKhachHang(12L, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("Khách hàng có bất động sản đã bán, không thể xóa", ex.getMessage());
        verify(khachHangRepository, never()).delete(any());
        verify(nhuCauRepository, never()).softDeleteByKhachHangId(any(), any());
        verify(batDongSanRepository, never()).softDeleteByKhachHangIdAndTinhTrang(any(), any(), any());
    }

    @Test
    void shouldThrowNotFoundWhenDeletingMissingKhachHang() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(nhanVienTaiKhoan(1L, true)));
        when(khachHangRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> khachHangService.deleteKhachHang(99L, adminPrincipal()));
    }

    @Test
    void shouldRejectDemotedAdminWhenUpdatingOrDeleting() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(nhanVienTaiKhoan(2L, false)));
        JwtPrincipal demotedAdmin = new JwtPrincipal(2L, "nv01", List.of("ROLE_NHAN_VIEN", "ROLE_ADMIN"));
        UpdateKhachHangRequest req = new UpdateKhachHangRequest(
                "Nguyễn Văn An", true, false, null, null, null, "0912345678", null, null);

        BusinessException updateEx = assertThrows(BusinessException.class,
                () -> khachHangService.updateKhachHang(12L, req, demotedAdmin));
        BusinessException deleteEx = assertThrows(BusinessException.class,
                () -> khachHangService.deleteKhachHang(12L, demotedAdmin));

        assertEquals(HttpStatus.FORBIDDEN, updateEx.getStatus());
        assertEquals(HttpStatus.FORBIDDEN, deleteEx.getStatus());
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
