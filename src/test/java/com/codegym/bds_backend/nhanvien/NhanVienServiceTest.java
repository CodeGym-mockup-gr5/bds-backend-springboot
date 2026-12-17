package com.codegym.bds_backend.nhanvien;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.auth.TaiKhoanService;
import com.codegym.bds_backend.chucvu.ChucVu;
import com.codegym.bds_backend.chucvu.ChucVuRepository;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.dto.CreateNhanVienRequest;
import com.codegym.bds_backend.nhanvien.dto.NhanVienResponse;
import com.codegym.bds_backend.nhanvien.dto.UpdateNhanVienRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class NhanVienServiceTest {
    @Mock
    private NhanVienRepository nhanVienRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private TaiKhoanService taiKhoanService;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private ChucVuRepository chucVuRepository;

    private NhanVienService service;

    @BeforeEach
    void setUp() {
        service = new NhanVienService(
                nhanVienRepository,
                taiKhoanRepository,
                taiKhoanService,
                khachHangRepository,
                chucVuRepository,
                mock(ApplicationEventPublisher.class));
        lenient().when(chucVuRepository.existsByMaAndDeletedAtIsNull(anyString())).thenReturn(true);
    }

    @Test
    void shouldFindDanhSachNhanVienWithPagingAndFilter() {
        NhanVien nv = createSampleNhanVien(1L, "MNV-001", "Nguyễn Văn A", "a@example.com", "0912345678");
        Pageable pageable = PageRequest.of(0, 10);
        when(nhanVienRepository.searchNhanVien(
                eq("MNV-001"), eq("Nguyễn"), eq("NHAN_VIEN"), eq("a@example.com"), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(nv), pageable, 1));
        when(chucVuRepository.findByMaIn(any())).thenReturn(List.of(chucVu("NHAN_VIEN", "Nhân viên")));

        PageResponse<NhanVienResponse> result = service.findDanhSachNhanVien(
                "MNV-001", "Nguyễn", "NHAN_VIEN", "a@example.com", pageable);

        assertNotNull(result);
        assertEquals(1, result.totalElements());
        assertEquals("MNV-001", result.content().get(0).maNv());
        assertEquals("Nguyễn Văn A", result.content().get(0).hoTen());
        assertEquals("NHAN_VIEN", result.content().get(0).chucVu());
        assertEquals("Nhân viên", result.content().get(0).tenChucVu());
    }

    @Test
    void shouldFindNhanVienByIdSuccessfully() {
        NhanVien nv = createSampleNhanVien(1L, "MNV-001", "Trần Thị B", "b@example.com", "0912345679");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(nv));
        when(chucVuRepository.findByMa("NHAN_VIEN")).thenReturn(Optional.of(chucVu("NHAN_VIEN", "Nhân viên")));

        NhanVienResponse response = service.findNhanVienById(1L);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("MNV-001", response.maNv());
        assertEquals("Trần Thị B", response.hoTen());
        assertEquals("Nhân viên", response.tenChucVu());
    }

    @Test
    void shouldThrowNotFoundWhenFindingNonExistentId() {
        when(nhanVienRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findNhanVienById(999L));
    }

    @Test
    void shouldCreateNhanVienSuccessfully() {
        CreateNhanVienRequest request = new CreateNhanVienRequest(
                "Lê Văn C",
                LocalDate.of(1995, 5, 20),
                GioiTinh.NAM,
                "123 Nguyễn Huệ, Đà Nẵng",
                "0912345680",
                "c.le@example.com",
                "NHAN_VIEN",
                null,
                "c.le");

        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("c.le@example.com")).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("c.le@example.com")).thenReturn(false);
        when(nhanVienRepository.existsBySoDienThoai("0912345680")).thenReturn(false);
        when(taiKhoanRepository.existsByTenDangNhap("c.le")).thenReturn(false);

        NhanVien saved = createSampleNhanVien(10L, null, "Lê Văn C", "c.le@example.com", "0912345680");
        when(nhanVienRepository.saveAndFlush(any(NhanVien.class))).thenReturn(saved);

        NhanVienResponse response = service.createNhanVien(request);

        ArgumentCaptor<NhanVien> captor = ArgumentCaptor.forClass(NhanVien.class);
        verify(nhanVienRepository).saveAndFlush(captor.capture());
        assertFalse(captor.getValue().isLaAdmin());
        assertNotNull(response);
        assertEquals("MNV-010", response.maNv());
        assertEquals("Lê Văn C", response.hoTen());
        verify(taiKhoanService).createTaiKhoanChoNhanVien(saved, "c.le");
    }

    @Test
    void createNhanVien_laAdminTrue_nemLoi400() {
        CreateNhanVienRequest request = new CreateNhanVienRequest(
                "Lê Văn C",
                LocalDate.of(1995, 5, 20),
                GioiTinh.NAM,
                "123 Nguyễn Huệ",
                "0912345680",
                "c@example.com",
                "NHAN_VIEN",
                true,
                null);

        BadRequestException e = assertThrows(BadRequestException.class, () -> service.createNhanVien(request));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertEquals("laAdmin", e.getErrors().get(0).field());
        assertEquals("Không thể tạo tài khoản Admin qua chức năng này", e.getErrors().get(0).message());
        verify(nhanVienRepository, never()).saveAndFlush(any());
        verify(taiKhoanService, never()).createTaiKhoanChoNhanVien(any(), any());
    }

    @Test
    void shouldThrowWhenCreatingWithExistingEmail() {
        CreateNhanVienRequest request = new CreateNhanVienRequest(
                "Lê Văn C",
                LocalDate.of(1995, 5, 20),
                GioiTinh.NAM,
                "123 Nguyễn Huệ",
                "0912345680",
                "trung@example.com",
                "NHAN_VIEN",
                false,
                null);

        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("trung@example.com")).thenReturn(true);

        BusinessException e = assertThrows(BusinessException.class, () -> service.createNhanVien(request));
        assertEquals("Email đã được sử dụng", e.getMessage());
        verify(nhanVienRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldThrowWhenCreatingWithExistingPhone() {
        CreateNhanVienRequest request = new CreateNhanVienRequest(
                "Lê Văn C",
                LocalDate.of(1995, 5, 20),
                GioiTinh.NAM,
                "123 Nguyễn Huệ",
                "0912345680",
                "c@example.com",
                "NHAN_VIEN",
                false,
                null);

        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("c@example.com")).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("c@example.com")).thenReturn(false);
        when(nhanVienRepository.existsBySoDienThoai("0912345680")).thenReturn(true);

        BusinessException e = assertThrows(BusinessException.class, () -> service.createNhanVien(request));
        assertEquals("Số điện thoại đã được sử dụng", e.getMessage());
        verify(nhanVienRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldThrowWhenCreatingWithExistingUsername() {
        CreateNhanVienRequest request = new CreateNhanVienRequest(
                "Lê Văn C",
                LocalDate.of(1995, 5, 20),
                GioiTinh.NAM,
                "123 Nguyễn Huệ",
                "0912345680",
                "c@example.com",
                "NHAN_VIEN",
                false,
                "c_user");

        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("c@example.com")).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("c@example.com")).thenReturn(false);
        when(nhanVienRepository.existsBySoDienThoai("0912345680")).thenReturn(false);
        when(taiKhoanRepository.existsByTenDangNhap("c_user")).thenReturn(true);

        BusinessException e = assertThrows(BusinessException.class, () -> service.createNhanVien(request));
        assertEquals("Tên đăng nhập đã tồn tại", e.getMessage());
        verify(nhanVienRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldUpdateNhanVienSuccessfully() {
        NhanVien existing = createSampleNhanVien(1L, "MNV-001", "Cũ", "cu@example.com", "0912345678");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(nhanVienRepository.existsByEmailIgnoreCaseAndIdNot("moi@example.com", 1L)).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("moi@example.com")).thenReturn(false);
        when(nhanVienRepository.existsBySoDienThoaiAndIdNot("0987654321", 1L)).thenReturn(false);
        when(nhanVienRepository.save(any(NhanVien.class))).thenAnswer(i -> i.getArgument(0));

        UpdateNhanVienRequest request = new UpdateNhanVienRequest(
                "Mới",
                LocalDate.of(1992, 1, 1),
                GioiTinh.NU,
                "Địa chỉ mới",
                "0987654321",
                "moi@example.com",
                "KE_TOAN",
                false);

        NhanVienResponse response = service.updateNhanVien(1L, request);

        assertNotNull(response);
        assertEquals("Mới", response.hoTen());
        assertEquals("moi@example.com", response.email());
        assertEquals("0987654321", response.soDienThoai());
        assertEquals("KE_TOAN", response.chucVu());
        assertFalse(response.laAdmin());
    }

    @Test
    void shouldThrowWhenUpdatingWithDuplicateEmail() {
        NhanVien existing = createSampleNhanVien(1L, "MNV-001", "Tên", "cu@example.com", "0912345678");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(nhanVienRepository.existsByEmailIgnoreCaseAndIdNot("trung@example.com", 1L)).thenReturn(true);

        UpdateNhanVienRequest request = new UpdateNhanVienRequest(
                "Tên",
                LocalDate.of(1992, 1, 1),
                GioiTinh.NAM,
                "Địa chỉ",
                "0912345678",
                "trung@example.com",
                "NHAN_VIEN",
                false);

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateNhanVien(1L, request));
        assertEquals("Email đã được sử dụng", e.getMessage());
    }

    @Test
    void shouldThrowWhenUpdatingWithDuplicatePhone() {
        NhanVien existing = createSampleNhanVien(1L, "MNV-001", "Tên", "email@example.com", "0912345678");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(nhanVienRepository.existsBySoDienThoaiAndIdNot("0999999999", 1L)).thenReturn(true);

        UpdateNhanVienRequest request = new UpdateNhanVienRequest(
                "Tên",
                LocalDate.of(1992, 1, 1),
                GioiTinh.NAM,
                "Địa chỉ",
                "0999999999",
                "email@example.com",
                "NHAN_VIEN",
                false);

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateNhanVien(1L, request));
        assertEquals("Số điện thoại đã được sử dụng", e.getMessage());
    }

    @Test
    void shouldDeleteNhanVienSuccessfully() {
        NhanVien existing = createSampleNhanVien(5L, "MNV-005", "Xóa", "xoa@example.com", "0912345688");
        when(nhanVienRepository.findById(5L)).thenReturn(Optional.of(existing));

        JwtPrincipal principal = new JwtPrincipal(1L, "admin", List.of("ROLE_ADMIN"));
        TaiKhoan adminAccount = new TaiKhoan();
        adminAccount.setId(1L);
        NhanVien adminNv = createSampleNhanVien(1L, "MNV-001", "Admin", "admin@example.com", "0912345601");
        adminAccount.setNhanVien(adminNv);

        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminAccount));

        service.deleteNhanVien(5L, principal);

        verify(nhanVienRepository).delete(existing);
    }

    @Test
    void shouldThrowWhenAdminDeletesSelf() {
        NhanVien adminNv = createSampleNhanVien(1L, "MNV-001", "Admin", "admin@example.com", "0912345601");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(adminNv));

        JwtPrincipal principal = new JwtPrincipal(101L, "admin", List.of("ROLE_ADMIN"));
        TaiKhoan adminAccount = new TaiKhoan();
        adminAccount.setId(101L);
        adminAccount.setNhanVien(adminNv);

        when(taiKhoanRepository.findWithChuSoHuuById(101L)).thenReturn(Optional.of(adminAccount));

        BusinessException e = assertThrows(BusinessException.class, () -> service.deleteNhanVien(1L, principal));
        assertEquals("Admin không thể tự xóa tài khoản của chính mình", e.getMessage());
        verify(nhanVienRepository, never()).delete(any());
    }

    @Test
    void shouldThrowWhenDeletingNonExistentId() {
        when(nhanVienRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.deleteNhanVien(999L, null));
    }

    @Test
    void updateNhanVien_nhanVienThuongGuiLaAdminTrue_nemLoi400() {
        NhanVien nv = createSampleNhanVien(1L, "MNV-001", "Tên", "a@x.com", "0900000000");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(nv));

        BadRequestException e = assertThrows(
                BadRequestException.class, () -> service.updateNhanVien(1L, updateRequest(true)));

        assertLoiThayDoiQuyenAdmin(e);
        assertFalse(nv.isLaAdmin());
        verify(nhanVienRepository, never()).save(any());
    }

    @Test
    void updateNhanVien_adminGuiLaAdminFalse_nemLoi400() {
        NhanVien admin = createSampleNhanVien(1L, "MNV-001", "Admin", "a@x.com", "0900000000");
        admin.setLaAdmin(true);
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(admin));

        BadRequestException e = assertThrows(
                BadRequestException.class, () -> service.updateNhanVien(1L, updateRequest(false)));

        assertLoiThayDoiQuyenAdmin(e);
        assertTrue(admin.isLaAdmin());
        verify(nhanVienRepository, never()).save(any());
    }

    @Test
    void updateNhanVien_khongGuiLaAdmin_giuNguyenQuyenAdmin() {
        NhanVien admin = createSampleNhanVien(1L, "MNV-001", "Admin", "a@x.com", "0900000000");
        admin.setLaAdmin(true);
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(nhanVienRepository.save(any(NhanVien.class))).thenAnswer(i -> i.getArgument(0));

        NhanVienResponse response = service.updateNhanVien(1L, updateRequest(null));

        assertTrue(response.laAdmin());
        assertEquals("TRUONG_PHONG", response.chucVu());
    }

    @Test
    void updateNhanVien_khongGuiLaAdmin_nhanVienThuongVanLaNhanVien() {
        NhanVien nv = createSampleNhanVien(1L, "MNV-001", "Tên", "a@x.com", "0900000000");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(nv));
        when(nhanVienRepository.save(any(NhanVien.class))).thenAnswer(i -> i.getArgument(0));

        NhanVienResponse response = service.updateNhanVien(1L, updateRequest(null));

        assertFalse(response.laAdmin());
    }

    @Test
    void createNhanVien_chucVuDaXoaHoacKhongTonTai_nemLoi400() {
        when(chucVuRepository.existsByMaAndDeletedAtIsNull("CV_DA_XOA")).thenReturn(false);
        CreateNhanVienRequest request = new CreateNhanVienRequest(
                "Lê Văn C", LocalDate.of(1995, 5, 20), GioiTinh.NAM, "HN",
                "0912345680", "c@example.com", "CV_DA_XOA", null, null);

        BadRequestException e = assertThrows(BadRequestException.class, () -> service.createNhanVien(request));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertEquals("chucVu", e.getErrors().get(0).field());
        assertEquals("Chức vụ không hợp lệ", e.getErrors().get(0).message());
        verify(nhanVienRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateNhanVien_doiSangChucVuDaXoa_nemLoi400() {
        NhanVien nv = createSampleNhanVien(1L, "MNV-001", "Tên", "a@x.com", "0900000000");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(nv));
        when(chucVuRepository.existsByMaAndDeletedAtIsNull("TRUONG_PHONG")).thenReturn(false);

        BadRequestException e = assertThrows(
                BadRequestException.class, () -> service.updateNhanVien(1L, updateRequest(null)));

        assertEquals("chucVu", e.getErrors().get(0).field());
        assertEquals("Chức vụ không hợp lệ", e.getErrors().get(0).message());
        verify(nhanVienRepository, never()).save(any());
    }

    @Test
    void updateNhanVien_giuNguyenChucVuDaXoa_vanLuuDuoc() {
        NhanVien nv = createSampleNhanVien(1L, "MNV-001", "Tên", "a@x.com", "0900000000");
        nv.setChucVu("CV001");
        when(nhanVienRepository.findById(1L)).thenReturn(Optional.of(nv));
        when(nhanVienRepository.save(any(NhanVien.class))).thenAnswer(i -> i.getArgument(0));
        ChucVu daXoa = chucVu("CV001", "Thực tập");
        daXoa.setDeletedAt(LocalDateTime.now());
        when(chucVuRepository.findByMa("CV001")).thenReturn(Optional.of(daXoa));
        UpdateNhanVienRequest request = new UpdateNhanVienRequest(
                "Tên", LocalDate.of(1990, 1, 1), GioiTinh.NAM, "HN",
                "0900000000", "a@x.com", "CV001", null);

        NhanVienResponse response = service.updateNhanVien(1L, request);

        assertEquals("CV001", response.chucVu());
        assertEquals("Thực tập", response.tenChucVu());
        verify(chucVuRepository, never()).existsByMaAndDeletedAtIsNull("CV001");
    }

    private static UpdateNhanVienRequest updateRequest(Boolean laAdmin) {
        return new UpdateNhanVienRequest(
                "Tên", LocalDate.of(1990, 1, 1), GioiTinh.NAM, "HN",
                "0900000000", "a@x.com", "TRUONG_PHONG", laAdmin);
    }

    private static void assertLoiThayDoiQuyenAdmin(BadRequestException e) {
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertEquals(1, e.getErrors().size());
        assertEquals("laAdmin", e.getErrors().get(0).field());
        assertEquals("Không thể thay đổi quyền Admin", e.getErrors().get(0).message());
    }

    private static ChucVu chucVu(String ma, String ten) {
        ChucVu chucVu = new ChucVu();
        chucVu.setMa(ma);
        chucVu.setTen(ten);
        return chucVu;
    }

    private static NhanVien createSampleNhanVien(
            Long id, String maNv, String hoTen, String email, String phone) {
        NhanVien nv = new NhanVien();
        nv.setId(id);
        nv.setMaNv(maNv);
        nv.setHoTen(hoTen);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("123 Phố Huế, Hà Nội");
        nv.setSoDienThoai(phone);
        nv.setEmail(email);
        nv.setChucVu("NHAN_VIEN");
        nv.setLaAdmin(false);
        return nv;
    }
}
