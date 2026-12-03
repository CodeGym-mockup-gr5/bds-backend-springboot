package com.codegym.bds_backend.khachhang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.khachhang.dto.KhachHangProfileResponse;
import com.codegym.bds_backend.khachhang.dto.UpdateKhachHangProfileRequest;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class KhachHangProfileServiceTest {
    private static final String SDT_CU = "0905123456";
    private static final String EMAIL_CU = "hoa.tran@example.com";
    private static final String CCCD_CU = "048195000123";
    private static final String MSG_DA_KHOA = "Thông tin định danh đã khóa, vui lòng liên hệ quản lý";

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private NhanVienRepository nhanVienRepository;

    @InjectMocks
    private KhachHangProfileService profileService;

    private TaiKhoan taiKhoan;
    private KhachHang khachHang;

    @BeforeEach
    void setUp() {
        khachHang = new KhachHang();
        khachHang.setId(20L);
        khachHang.setMaKh("MKH-0020");
        khachHang.setHoTen("Trần Thị Hoa");
        khachHang.setNgaySinh(LocalDate.of(1995, 8, 15));
        khachHang.setGioiTinh(GioiTinh.NU);
        khachHang.setDiaChi("10 Lê Lợi, Đà Nẵng");
        khachHang.setSoDienThoai(SDT_CU);
        khachHang.setEmail(EMAIL_CU);
        khachHang.setSoCccd(CCCD_CU);
        khachHang.setLaKhMua(true);
        khachHang.setLaKhBan(false);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);

        taiKhoan = new TaiKhoan();
        taiKhoan.setId(5L);
        taiKhoan.setKhachHang(khachHang);
    }

    @Test
    void shouldGetProfileKhachHangSuccessfully() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        KhachHangProfileResponse response = profileService.getProfileKhachHang(5L);

        assertNotNull(response);
        assertEquals(20L, response.id());
        assertEquals("MKH-0020", response.maKh());
        assertEquals("Trần Thị Hoa", response.hoTen());
        assertEquals(LocalDate.of(1995, 8, 15), response.ngaySinh());
        assertEquals(GioiTinh.NU, response.gioiTinh());
        assertEquals("10 Lê Lợi, Đà Nẵng", response.diaChi());
        assertEquals(SDT_CU, response.soDienThoai());
        assertEquals(EMAIL_CU, response.email());
        assertEquals(CCCD_CU, response.soCccd());
        assertTrue(response.laKhMua());
        assertFalse(response.laKhBan());
        assertEquals(TrangThaiDuyet.DA_DUYET, response.trangThaiDuyet());
        assertNull(response.lyDoTuChoi());
        assertTrue(response.coTheSuaThongTinDinhDanh());
    }

    @Test
    void shouldReturnLyDoTuChoiAndEditableFlagWhenKhachBiTuChoi() {
        khachBan(TrangThaiDuyet.TU_CHOI);
        khachHang.setLyDoTuChoi("Số CCCD không khớp với giấy tờ");
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        KhachHangProfileResponse response = profileService.getProfileKhachHang(5L);

        assertEquals(TrangThaiDuyet.TU_CHOI, response.trangThaiDuyet());
        assertEquals("Số CCCD không khớp với giấy tờ", response.lyDoTuChoi());
        assertTrue(response.coTheSuaThongTinDinhDanh());
    }

    @Test
    void shouldLockThongTinDinhDanhWhenKhachBanChoDuyetOrDaDuyet() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        khachBan(TrangThaiDuyet.CHO_DUYET);
        assertFalse(profileService.getProfileKhachHang(5L).coTheSuaThongTinDinhDanh());

        khachBan(TrangThaiDuyet.DA_DUYET);
        assertFalse(profileService.getProfileKhachHang(5L).coTheSuaThongTinDinhDanh());
    }

    @Test
    void shouldThrowNotFoundExceptionWhenTaiKhoanNotFound() {
        when(taiKhoanRepository.findWithChuSoHuuById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> profileService.getProfileKhachHang(999L));
    }

    @Test
    void shouldThrowNotFoundExceptionWhenKhachHangDeleted() {
        khachHang.setDeletedAt(LocalDateTime.now());
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        assertThrows(NotFoundException.class, () -> profileService.getProfileKhachHang(5L));
    }

    @Test
    void shouldUpdateThongTinDinhDanhWhenKhachChiMua() {
        stubTaiKhoanAndSave();
        when(khachHangRepository.existsByEmailIgnoreCaseAndIdNot("moi@example.com", 20L)).thenReturn(false);
        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("moi@example.com")).thenReturn(false);
        when(khachHangRepository.countSoCccdIncludingDeleted("048195000999", 20L)).thenReturn(0L);

        KhachHangProfileResponse updated = profileService.updateProfileKhachHang(5L, request(
                "  Trần Thị Hoa Mới  ", "  20 Bạch Đằng, Đà Nẵng  ", "0912000111", " Moi@Example.com ",
                "048195000999"));

        assertEquals("Trần Thị Hoa Mới", updated.hoTen());
        assertEquals("20 Bạch Đằng, Đà Nẵng", updated.diaChi());
        assertEquals("0912000111", updated.soDienThoai());
        assertEquals("moi@example.com", updated.email());
        assertEquals("048195000999", updated.soCccd());
        assertTrue(updated.coTheSuaThongTinDinhDanh());
        verify(khachHangRepository).save(khachHang);
    }

    @Test
    void shouldAllowKhachChiMuaToClearSoCccd() {
        stubTaiKhoanAndSave();

        KhachHangProfileResponse updated = profileService.updateProfileKhachHang(5L,
                request("Trần Thị Hoa", "10 Lê Lợi", SDT_CU, EMAIL_CU, "   "));

        assertNull(updated.soCccd());
        verify(khachHangRepository, never()).countSoCccdIncludingDeleted(anyString(), anyLong());
    }

    @Test
    void shouldUpdateThongTinDinhDanhWhenKhachBanBiTuChoi() {
        khachBan(TrangThaiDuyet.TU_CHOI);
        khachHang.setLyDoTuChoi("Số CCCD không khớp với giấy tờ");
        stubTaiKhoanAndSave();
        when(khachHangRepository.countSoCccdIncludingDeleted("048195000777", 20L)).thenReturn(0L);

        KhachHangProfileResponse updated = profileService.updateProfileKhachHang(5L,
                request("Trần Thị Hoa", "10 Lê Lợi", "0912000222", EMAIL_CU, "048195000777"));

        assertEquals("048195000777", updated.soCccd());
        assertEquals("0912000222", updated.soDienThoai());
        assertEquals(TrangThaiDuyet.TU_CHOI, updated.trangThaiDuyet());
        assertEquals("Số CCCD không khớp với giấy tờ", updated.lyDoTuChoi());
        verify(khachHangRepository, never()).existsByEmailIgnoreCaseAndIdNot(anyString(), anyLong());
    }

    @Test
    void shouldRejectClearingSoCccdWhenKhachBanBiTuChoi() {
        khachBan(TrangThaiDuyet.TU_CHOI);
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        BusinessException ex = assertThrows(BusinessException.class, () -> profileService
                .updateProfileKhachHang(5L, request("Trần Thị Hoa", null, SDT_CU, EMAIL_CU, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("soCccd", ex.getErrors().get(0).field());
        assertEquals("Khách bán cần có số CCCD", ex.getMessage());
        assertEquals(CCCD_CU, khachHang.getSoCccd());
        verify(khachHangRepository, never()).save(any());
    }

    @Test
    void shouldRequireEmailWhenSuaThongTinDinhDanh() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        BusinessException ex = assertThrows(BusinessException.class, () -> profileService
                .updateProfileKhachHang(5L, request("Trần Thị Hoa", null, SDT_CU, null, CCCD_CU)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("email", ex.getErrors().get(0).field());
        verify(khachHangRepository, never()).save(any());
    }

    @Test
    void shouldThrowConflictWhenEmailDuplicatesKhachHangKhac() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));
        when(khachHangRepository.existsByEmailIgnoreCaseAndIdNot("trung@example.com", 20L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> profileService.updateProfileKhachHang(
                5L, request("Trần Thị Hoa", null, SDT_CU, "trung@example.com", CCCD_CU)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("email", ex.getErrors().get(0).field());
        assertEquals("Email đã được sử dụng", ex.getMessage());
        assertEquals(EMAIL_CU, khachHang.getEmail());
        verify(khachHangRepository, never()).save(any());
    }

    @Test
    void shouldThrowConflictWhenEmailDuplicatesNhanVien() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));
        when(khachHangRepository.existsByEmailIgnoreCaseAndIdNot("nv@example.com", 20L)).thenReturn(false);
        when(nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted("nv@example.com")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> profileService.updateProfileKhachHang(
                5L, request("Trần Thị Hoa", null, SDT_CU, "nv@example.com", CCCD_CU)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("email", ex.getErrors().get(0).field());
        verify(khachHangRepository, never()).save(any());
    }

    @Test
    void shouldThrowConflictWhenSoCccdDuplicatesIncludingDeleted() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));
        when(khachHangRepository.countSoCccdIncludingDeleted("048195000888", 20L)).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class, () -> profileService.updateProfileKhachHang(
                5L, request("Trần Thị Hoa", null, SDT_CU, EMAIL_CU, "048195000888")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("soCccd", ex.getErrors().get(0).field());
        assertEquals("Số CCCD đã tồn tại", ex.getErrors().get(0).message());
        assertEquals(CCCD_CU, khachHang.getSoCccd());
        verify(khachHangRepository, never()).save(any());
    }

    @Test
    void shouldThrowConflictWhenChangingSoCccdWhileChoDuyet() {
        assertLockedConflict(TrangThaiDuyet.CHO_DUYET, request("Trần Thị Hoa", null, SDT_CU, EMAIL_CU,
                "048195000999"), "soCccd");
    }

    @Test
    void shouldThrowConflictWhenChangingEmailWhileChoDuyet() {
        assertLockedConflict(TrangThaiDuyet.CHO_DUYET, request("Trần Thị Hoa", null, SDT_CU, "moi@example.com",
                CCCD_CU), "email");
    }

    @Test
    void shouldThrowConflictWhenChangingSoDienThoaiWhileDaDuyet() {
        assertLockedConflict(TrangThaiDuyet.DA_DUYET, request("Trần Thị Hoa", null, "0912000111", EMAIL_CU,
                CCCD_CU), "soDienThoai");
    }

    @Test
    void shouldThrowConflictWhenChangingSoCccdWhileDaDuyet() {
        assertLockedConflict(TrangThaiDuyet.DA_DUYET, request("Trần Thị Hoa", null, SDT_CU, EMAIL_CU,
                "048195000999"), "soCccd");
    }

    @Test
    void shouldIgnoreUnchangedOrMissingThongTinDinhDanhWhenLocked() {
        khachBan(TrangThaiDuyet.DA_DUYET);
        stubTaiKhoanAndSave();

        KhachHangProfileResponse updated = profileService.updateProfileKhachHang(5L,
                request("Trần Thị Hoa Mới", "   ", SDT_CU, "HOA.TRAN@example.com", null));

        assertEquals("Trần Thị Hoa Mới", updated.hoTen());
        assertNull(updated.diaChi());
        assertEquals(SDT_CU, updated.soDienThoai());
        assertEquals(EMAIL_CU, updated.email());
        assertEquals(CCCD_CU, updated.soCccd());
        assertFalse(updated.coTheSuaThongTinDinhDanh());
        verify(khachHangRepository, never()).countSoCccdIncludingDeleted(anyString(), anyLong());
        verify(khachHangRepository, never()).existsByEmailIgnoreCaseAndIdNot(anyString(), anyLong());
    }

    private void assertLockedConflict(TrangThaiDuyet trangThai, UpdateKhachHangProfileRequest request,
            String field) {
        khachBan(trangThai);
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> profileService.updateProfileKhachHang(5L, request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals(MSG_DA_KHOA, ex.getMessage());
        assertEquals(field, ex.getErrors().get(0).field());
        assertEquals(SDT_CU, khachHang.getSoDienThoai());
        assertEquals(EMAIL_CU, khachHang.getEmail());
        assertEquals(CCCD_CU, khachHang.getSoCccd());
        verify(khachHangRepository, never()).save(any());
    }

    private void khachBan(TrangThaiDuyet trangThai) {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(trangThai);
    }

    private void stubTaiKhoanAndSave() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.of(taiKhoan));
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static UpdateKhachHangProfileRequest request(
            String hoTen, String diaChi, String soDienThoai, String email, String soCccd) {
        return new UpdateKhachHangProfileRequest(
                hoTen, LocalDate.of(1995, 8, 15), GioiTinh.NU, diaChi, soDienThoai, email, soCccd);
    }
}
