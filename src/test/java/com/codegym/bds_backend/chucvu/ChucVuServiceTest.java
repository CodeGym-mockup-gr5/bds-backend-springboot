package com.codegym.bds_backend.chucvu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.chucvu.dto.ChucVuRequest;
import com.codegym.bds_backend.chucvu.dto.ChucVuResponse;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ChucVuServiceTest {
    private static final JwtPrincipal ADMIN = new JwtPrincipal(1L, "admin", List.of("ROLE_ADMIN"));

    @Mock
    private ChucVuRepository chucVuRepository;

    @Mock
    private NhanVienRepository nhanVienRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private ChucVuService service;

    private final List<ChucVu> bangChucVu = new ArrayList<>();
    private long idTiepTheo = 1;

    @BeforeEach
    void setUp() {
        bangChucVu.add(chucVu("TRUONG_PHONG", "Trưởng phòng", null));
        bangChucVu.add(chucVu("KE_TOAN", "Kế toán", null));
        bangChucVu.add(chucVu("NHAN_VIEN", "Nhân viên", null));
    }

    @Test
    void createChucVu_sinhMaLanLuotCV001RoiCV002() {
        moPhongAdmin(true);
        moPhongBangChucVu();

        ChucVuResponse dauTien = service.createChucVu(new ChucVuRequest("  Thực tập  "), ADMIN);
        ChucVuResponse thuHai = service.createChucVu(new ChucVuRequest("Cộng tác viên"), ADMIN);

        assertEquals("CV001", dauTien.ma());
        assertEquals("Thực tập", dauTien.ten());
        assertEquals("CV002", thuHai.ma());
    }

    @Test
    void createChucVu_tinhCaMaDaXoa() {
        moPhongAdmin(true);
        bangChucVu.add(chucVu("CV001", "Cũ một", null));
        bangChucVu.add(chucVu("CV007", "Cũ bảy", LocalDateTime.now()));
        moPhongBangChucVu();

        ChucVuResponse response = service.createChucVu(new ChucVuRequest("Mới"), ADMIN);

        assertEquals("CV008", response.ma());
    }

    @Test
    void createChucVu_trungTenKhacHoaThuong_nem409() {
        moPhongAdmin(true);
        when(chucVuRepository.findAllForUpdate()).thenReturn(bangChucVu);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.createChucVu(new ChucVuRequest("  kẾ TOÁN "), ADMIN));

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals("ten", e.getErrors().get(0).field());
        assertEquals("Tên chức vụ đã tồn tại", e.getErrors().get(0).message());
        verify(chucVuRepository, never()).saveAndFlush(any());
    }

    @Test
    void createChucVu_trungTenChucVuDaXoa_vanChoTao() {
        moPhongAdmin(true);
        bangChucVu.add(chucVu("CV001", "Thực tập", LocalDateTime.now()));
        moPhongBangChucVu();

        ChucVuResponse response = service.createChucVu(new ChucVuRequest("Thực tập"), ADMIN);

        assertEquals("CV002", response.ma());
    }

    @Test
    void updateChucVu_doiTenGiuNguyenMa() {
        moPhongAdmin(true);
        when(chucVuRepository.findAllForUpdate()).thenReturn(bangChucVu);
        when(nhanVienRepository.countByChucVu("KE_TOAN")).thenReturn(3L);
        Long id = bangChucVu.get(1).getId();

        ChucVuResponse response = service.updateChucVu(id, new ChucVuRequest(" Kế toán trưởng "), ADMIN);

        assertEquals("KE_TOAN", response.ma());
        assertEquals("Kế toán trưởng", response.ten());
        assertEquals(3L, response.soNhanVien());
    }

    @Test
    void updateChucVu_giuNguyenTenCuaChinhNo_khongBaoTrung() {
        moPhongAdmin(true);
        when(chucVuRepository.findAllForUpdate()).thenReturn(bangChucVu);
        Long id = bangChucVu.get(1).getId();

        ChucVuResponse response = service.updateChucVu(id, new ChucVuRequest("KẾ TOÁN"), ADMIN);

        assertEquals("KẾ TOÁN", response.ten());
    }

    @Test
    void updateChucVu_daXoa_nem404() {
        moPhongAdmin(true);
        ChucVu daXoa = chucVu("CV001", "Đã xóa", LocalDateTime.now());
        bangChucVu.add(daXoa);
        when(chucVuRepository.findAllForUpdate()).thenReturn(bangChucVu);

        assertThrows(NotFoundException.class,
                () -> service.updateChucVu(daXoa.getId(), new ChucVuRequest("Tên"), ADMIN));
    }

    @Test
    void deleteChucVu_khongTonTai_nem404() {
        moPhongAdmin(true);
        when(chucVuRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.deleteChucVu(99L, ADMIN));
        verify(chucVuRepository, never()).delete(any());
    }

    @Test
    void findDanhSachChucVu_taiKhoanKhongPhaiAdminTrongDb_nem403() {
        moPhongAdmin(false);

        BusinessException e = assertThrows(BusinessException.class, () -> service.findDanhSachChucVu(ADMIN));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        verify(chucVuRepository, never()).findDanhSachChucVu();
    }

    private void moPhongBangChucVu() {
        when(chucVuRepository.findAllForUpdate()).thenAnswer(invocation -> new ArrayList<>(bangChucVu));
        when(chucVuRepository.saveAndFlush(any(ChucVu.class))).thenAnswer(invocation -> {
            ChucVu moi = invocation.getArgument(0);
            moi.setId(idTiepTheo++);
            bangChucVu.add(moi);
            return moi;
        });
    }

    private void moPhongAdmin(boolean laAdmin) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setLaAdmin(laAdmin);
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setNhanVien(nhanVien);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoan));
    }

    private ChucVu chucVu(String ma, String ten, LocalDateTime deletedAt) {
        ChucVu chucVu = new ChucVu();
        chucVu.setId(100 + idTiepTheo++);
        chucVu.setMa(ma);
        chucVu.setTen(ten);
        chucVu.setDeletedAt(deletedAt);
        return chucVu;
    }
}
