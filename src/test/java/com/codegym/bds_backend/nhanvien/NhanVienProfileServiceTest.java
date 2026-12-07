package com.codegym.bds_backend.nhanvien;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.chucvu.ChucVu;
import com.codegym.bds_backend.chucvu.ChucVuRepository;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.nhanvien.dto.NhanVienProfileResponse;
import com.codegym.bds_backend.nhanvien.dto.UpdateNhanVienProfileRequest;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NhanVienProfileServiceTest {

    @Mock
    private NhanVienRepository nhanVienRepository;

    @Mock
    private ChucVuRepository chucVuRepository;

    @InjectMocks
    private NhanVienProfileService profileService;

    private NhanVien nhanVien;

    @BeforeEach
    void setUp() {
        nhanVien = new NhanVien();
        nhanVien.setId(101L);
        nhanVien.setMaNv("MNV-101");
        nhanVien.setHoTen("Nguyễn Thành Long");
        nhanVien.setNgaySinh(LocalDate.of(1988, 3, 14));
        nhanVien.setGioiTinh(GioiTinh.NAM);
        nhanVien.setDiaChi("12 ngõ 34 đường Nguyễn Trãi, Hà Nội");
        nhanVien.setSoDienThoai("0912345601");
        nhanVien.setEmail("long.nt@example.com");
        nhanVien.setChucVu("TRUONG_PHONG");
        nhanVien.setLaAdmin(true);
    }

    @Test
    void shouldGetProfileNhanVienSuccessfully() {
        when(nhanVienRepository.findByTaiKhoanId(1L)).thenReturn(Optional.of(nhanVien));
        ChucVu truongPhong = new ChucVu();
        truongPhong.setMa("TRUONG_PHONG");
        truongPhong.setTen("Trưởng phòng");
        when(chucVuRepository.findByMa("TRUONG_PHONG")).thenReturn(Optional.of(truongPhong));

        NhanVienProfileResponse response = profileService.getProfileNhanVien(1L);

        assertNotNull(response);
        assertEquals("MNV-101", response.maNv());
        assertEquals("Nguyễn Thành Long", response.hoTen());
        assertEquals("long.nt@example.com", response.email());
        assertEquals("TRUONG_PHONG", response.chucVu());
        assertEquals("Trưởng phòng", response.tenChucVu());
    }

    @Test
    void shouldThrowNotFoundExceptionWhenNhanVienNotFound() {
        when(nhanVienRepository.findByTaiKhoanId(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> profileService.getProfileNhanVien(999L));
    }

    @Test
    void shouldUpdateAllowedProfileFieldsAndKeepEmailAndPhoneUnchanged() {
        when(nhanVienRepository.findByTaiKhoanId(1L)).thenReturn(Optional.of(nhanVien));
        when(nhanVienRepository.save(any(NhanVien.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateNhanVienProfileRequest request = new UpdateNhanVienProfileRequest(
                "Nguyễn Thành Long Mới",
                LocalDate.of(1990, 5, 20),
                GioiTinh.NAM,
                "Địa chỉ mới cập nhật");

        NhanVienProfileResponse updated = profileService.updateProfileNhanVien(1L, request);

        assertEquals("Nguyễn Thành Long Mới", updated.hoTen());
        assertEquals(LocalDate.of(1990, 5, 20), updated.ngaySinh());
        assertEquals("Địa chỉ mới cập nhật", updated.diaChi());
        assertEquals("long.nt@example.com", updated.email());
        assertEquals("0912345601", updated.soDienThoai());
        assertEquals("TRUONG_PHONG", updated.chucVu());
        verify(nhanVienRepository).save(nhanVien);
    }
}
