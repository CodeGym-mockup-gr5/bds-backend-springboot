package com.codegym.bds_backend.nhucau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.dto.NhuCauFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import com.codegym.bds_backend.nhucau.dto.ThongKeTrangThaiNhuCauResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class NhuCauServiceTest {
    private static final Long ADMIN_ID = 1L;
    private static final Long NHAN_VIEN_ID = 2L;

    @Mock
    private NhuCauRepository nhuCauRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private NhuCauService nhuCauService;

    private NhuCau nhuCau;

    @BeforeEach
    void setUp() {
        KhachHang khachHang = new KhachHang();
        khachHang.setId(203L);
        khachHang.setMaKh("KH203");
        khachHang.setHoTen("Trần Thị Bình");

        nhuCau = new NhuCau();
        nhuCau.setId(501L);
        nhuCau.setMaNc("NC501");
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(LoaiBds.NHA_O);
        nhuCau.setViTri(ViTri.TRUNG_TAM);
        nhuCau.setDienTichMin(new BigDecimal("50"));
        nhuCau.setDienTichMax(new BigDecimal("80"));
        nhuCau.setTrangThai(TrangThaiNhuCau.CHO_DUYET);
    }

    private TaiKhoan taiKhoanNhanVien(Long id, boolean laAdmin) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setLaAdmin(laAdmin);
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(id);
        taiKhoan.setNhanVien(nhanVien);
        return taiKhoan;
    }

    @Test
    void shouldApproveNhuCauWhenChoDuyet() {
        when(nhuCauRepository.findForUpdateWithKhachHangById(501L)).thenReturn(Optional.of(nhuCau));

        NhuCauResponse ketQua = nhuCauService.approveNhuCau(501L, ADMIN_ID);

        assertEquals(TrangThaiNhuCau.DA_DUYET, nhuCau.getTrangThai());
        assertEquals(TrangThaiNhuCau.DA_DUYET, ketQua.trangThai());
        assertEquals("NC501", ketQua.maNc());
        assertEquals("KH203", ketQua.maKh());
        assertEquals("Trần Thị Bình", ketQua.tenKhachHang());
        assertNull(ketQua.lyDoTuChoi());
        verify(nhuCauRepository).findForUpdateWithKhachHangById(501L);
    }

    @Test
    void shouldRejectNhuCauAndTrimLyDo() {
        when(nhuCauRepository.findForUpdateWithKhachHangById(501L)).thenReturn(Optional.of(nhuCau));

        NhuCauResponse ketQua = nhuCauService.rejectNhuCau(501L, "   Thông tin không rõ ràng  ", ADMIN_ID);

        assertEquals(TrangThaiNhuCau.TU_CHOI, nhuCau.getTrangThai());
        assertEquals("Thông tin không rõ ràng", nhuCau.getLyDoTuChoi());
        assertEquals(TrangThaiNhuCau.TU_CHOI, ketQua.trangThai());
        assertEquals("Thông tin không rõ ràng", ketQua.lyDoTuChoi());
        verify(nhuCauRepository).findForUpdateWithKhachHangById(501L);
    }

    @Test
    void shouldThrowConflictWhenApproveNhuCauKhongChoDuyet() {
        nhuCau.setTrangThai(TrangThaiNhuCau.TU_CHOI);
        when(nhuCauRepository.findForUpdateWithKhachHangById(501L)).thenReturn(Optional.of(nhuCau));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauService.approveNhuCau(501L, ADMIN_ID));

        assertEquals(HttpStatus.CONFLICT, loi.getStatus());
        assertEquals("Nhu cầu không ở trạng thái chờ duyệt", loi.getMessage());
        assertEquals(TrangThaiNhuCau.TU_CHOI, nhuCau.getTrangThai());
    }

    @Test
    void shouldRejectNhuCauDaDuyetWhenHauKiem() {
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        when(nhuCauRepository.findForUpdateWithKhachHangById(501L)).thenReturn(Optional.of(nhuCau));

        nhuCauService.rejectNhuCau(501L, " Lý do ", ADMIN_ID);

        assertEquals(TrangThaiNhuCau.TU_CHOI, nhuCau.getTrangThai());
        assertEquals("Lý do", nhuCau.getLyDoTuChoi());
    }

    @Test
    void shouldThrowConflictWhenRejectNhuCauDaTuChoi() {
        nhuCau.setTrangThai(TrangThaiNhuCau.TU_CHOI);
        nhuCau.setLyDoTuChoi("Cũ");
        when(nhuCauRepository.findForUpdateWithKhachHangById(501L)).thenReturn(Optional.of(nhuCau));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauService.rejectNhuCau(501L, "Lý do", ADMIN_ID));

        assertEquals(HttpStatus.CONFLICT, loi.getStatus());
        assertEquals("Cũ", nhuCau.getLyDoTuChoi());
    }

    @Test
    void shouldThrowNotFoundWhenNhuCauKhongTonTai() {
        when(nhuCauRepository.findForUpdateWithKhachHangById(999L)).thenReturn(Optional.empty());

        NotFoundException loiDuyet = assertThrows(NotFoundException.class,
                () -> nhuCauService.approveNhuCau(999L, ADMIN_ID));
        NotFoundException loiTuChoi = assertThrows(NotFoundException.class,
                () -> nhuCauService.rejectNhuCau(999L, "Lý do", ADMIN_ID));

        assertEquals("Không tìm thấy nhu cầu", loiDuyet.getMessage());
        assertEquals("Không tìm thấy nhu cầu", loiTuChoi.getMessage());
    }

    @Test
    void shouldOnlyReturnDaDuyetWhenNhanVienLocChoDuyet() {
        when(taiKhoanRepository.findWithChuSoHuuById(NHAN_VIEN_ID))
                .thenReturn(Optional.of(taiKhoanNhanVien(NHAN_VIEN_ID, false)));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        NhuCauFilter filter = new NhuCauFilter(TrangThaiNhuCau.CHO_DUYET, null, null, null, null);

        try (MockedStatic<NhuCauSpecification> spec = mockStatic(NhuCauSpecification.class, CALLS_REAL_METHODS)) {
            nhuCauService.findNhuCau(NHAN_VIEN_ID, filter, 0, 10);

            spec.verify(() -> NhuCauSpecification.timNhuCau(
                    ArgumentMatchers.argThat(f -> f.trangThai() == TrangThaiNhuCau.DA_DUYET)));
        }
    }

    @Test
    void shouldKeepTrangThaiFilterWhenAdminLoc() {
        when(taiKhoanRepository.findWithChuSoHuuById(ADMIN_ID))
                .thenReturn(Optional.of(taiKhoanNhanVien(ADMIN_ID, true)));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(nhuCau)));
        NhuCauFilter filter = new NhuCauFilter(TrangThaiNhuCau.CHO_DUYET, null, null, null, " nc5 ");

        try (MockedStatic<NhuCauSpecification> spec = mockStatic(NhuCauSpecification.class, CALLS_REAL_METHODS)) {
            PageResponse<NhuCauResponse> ketQua = nhuCauService.findNhuCau(ADMIN_ID, filter, 0, 10);

            spec.verify(() -> NhuCauSpecification.timNhuCau(ArgumentMatchers.argThat(
                    f -> f.trangThai() == TrangThaiNhuCau.CHO_DUYET && "nc5".equals(f.q()))));
            assertEquals(1, ketQua.totalElements());
            assertEquals("NC501", ketQua.content().get(0).maNc());
        }
    }

    @Test
    void shouldCountNhuCauTheoTrangThai() {
        when(nhuCauRepository.countNhuCauGroupByTrangThai()).thenReturn(List.of(
                new SoLuongTheoTrangThai(TrangThaiNhuCau.CHO_DUYET, 2L),
                new SoLuongTheoTrangThai(TrangThaiNhuCau.DA_DUYET, 5L),
                new SoLuongTheoTrangThai(TrangThaiNhuCau.TU_CHOI, 1L)));

        ThongKeTrangThaiNhuCauResponse ketQua = nhuCauService.countNhuCauTheoTrangThai();

        assertEquals(new ThongKeTrangThaiNhuCauResponse(8L, 2L, 5L, 1L), ketQua);
    }

    @Test
    void shouldReturnZeroWhenTrangThaiKhongCoNhuCau() {
        when(nhuCauRepository.countNhuCauGroupByTrangThai())
                .thenReturn(List.of(new SoLuongTheoTrangThai(TrangThaiNhuCau.DA_DUYET, 9L)));

        ThongKeTrangThaiNhuCauResponse ketQua = nhuCauService.countNhuCauTheoTrangThai();

        assertEquals(new ThongKeTrangThaiNhuCauResponse(9L, 0L, 9L, 0L), ketQua);
    }
}
