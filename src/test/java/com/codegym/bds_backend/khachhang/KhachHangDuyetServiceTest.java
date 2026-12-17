package com.codegym.bds_backend.khachhang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.DuyetKhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangChoDuyetResponse;
import com.codegym.bds_backend.nhanvien.NhanVien;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class KhachHangDuyetServiceTest {

    @Mock
    private KhachHangRepository khachHangRepository;
    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private KhachHangDuyetService khachHangDuyetService;

    @Test
    void shouldApproveKhachHangWhenKhachHangChoDuyet() {
        KhachHang khachHang = khachHang(12L, true, TrangThaiDuyet.CHO_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

        DuyetKhachHangResponse response = khachHangDuyetService.approveKhachHang(12L, adminPrincipal());

        assertEquals(TrangThaiDuyet.DA_DUYET, khachHang.getTrangThaiDuyet());
        assertEquals(12L, response.id());
        assertEquals("KH012", response.maKh());
        assertEquals(Boolean.TRUE, response.laKhBan());
        assertEquals("DA_DUYET", response.trangThaiDuyet());
        assertNull(response.lyDoTuChoi());
    }

    @Test
    void shouldClearLyDoTuChoiWhenApproveKhachHangGuiLai() {
        KhachHang khachHang = khachHang(12L, true, TrangThaiDuyet.CHO_DUYET);
        khachHang.setLyDoTuChoi("Lý do cũ");
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

        khachHangDuyetService.approveKhachHang(12L, adminPrincipal());

        assertEquals(TrangThaiDuyet.DA_DUYET, khachHang.getTrangThaiDuyet());
        assertNull(khachHang.getLyDoTuChoi());
    }

    @Test
    void shouldRejectKhachHangWithTrimmedLyDoWhenChoDuyet() {
        KhachHang khachHang = khachHang(12L, true, TrangThaiDuyet.CHO_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

        DuyetKhachHangResponse response = khachHangDuyetService
                .rejectKhachHang(12L, "  Số CCCD không khớp với giấy tờ  ", adminPrincipal());

        assertEquals(TrangThaiDuyet.TU_CHOI, khachHang.getTrangThaiDuyet());
        assertEquals("Số CCCD không khớp với giấy tờ", khachHang.getLyDoTuChoi());
        assertEquals(Boolean.TRUE, khachHang.isLaKhBan());
        assertEquals("TU_CHOI", response.trangThaiDuyet());
        assertEquals("Số CCCD không khớp với giấy tờ", response.lyDoTuChoi());
    }

    @Test
    void shouldThrowConflictWhenRejectKhachHangNotChoDuyet() {
        for (TrangThaiDuyet trangThai : List.of(TrangThaiDuyet.DA_DUYET, TrangThaiDuyet.TU_CHOI)) {
            KhachHang khachHang = khachHang(12L, true, trangThai);
            when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
            when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

            BusinessException e = assertThrows(BusinessException.class,
                    () -> khachHangDuyetService.rejectKhachHang(12L, "Lý do", adminPrincipal()));

            assertEquals(HttpStatus.CONFLICT, e.getStatus());
            assertEquals("Khách hàng không ở trạng thái chờ duyệt", e.getMessage());
            assertEquals(trangThai, khachHang.getTrangThaiDuyet());
            assertNull(khachHang.getLyDoTuChoi());
        }
    }

    @Test
    void shouldThrowConflictWhenRejectKhachChiMua() {
        KhachHang khachHang = khachHang(12L, false, TrangThaiDuyet.CHO_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

        BusinessException e = assertThrows(BusinessException.class,
                () -> khachHangDuyetService.rejectKhachHang(12L, "Lý do", adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertNull(khachHang.getLyDoTuChoi());
    }

    @Test
    void shouldThrowNotFoundWhenRejectKhachHangDoesNotExist() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> khachHangDuyetService.rejectKhachHang(99L, "Lý do", adminPrincipal()));
    }

    @Test
    void shouldForbidRejectWhenTaiKhoanNotAdminInDb() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, false)));

        BusinessException e = assertThrows(BusinessException.class,
                () -> khachHangDuyetService.rejectKhachHang(12L, "Lý do", adminPrincipal()));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        verify(khachHangRepository, never()).findForUpdateById(any());
    }

    @Test
    void shouldThrowNotFoundExceptionWhenKhachHangDoesNotExist() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> khachHangDuyetService.approveKhachHang(99L, adminPrincipal()));
    }

    @Test
    void shouldThrowBusinessExceptionWhenKhachHangDaDuyet() {
        KhachHang khachHang = khachHang(12L, true, TrangThaiDuyet.DA_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

        BusinessException e = assertThrows(BusinessException.class,
                () -> khachHangDuyetService.approveKhachHang(12L, adminPrincipal()));

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals("Khách hàng không ở trạng thái chờ duyệt", e.getMessage());
        assertEquals(TrangThaiDuyet.DA_DUYET, khachHang.getTrangThaiDuyet());
    }

    @Test
    void shouldThrowBusinessExceptionWhenKhachHangChuaDangKyBan() {
        KhachHang khachHang = khachHang(12L, false, TrangThaiDuyet.CHO_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findForUpdateById(12L)).thenReturn(Optional.of(khachHang));

        BusinessException e = assertThrows(BusinessException.class,
                () -> khachHangDuyetService.approveKhachHang(12L, adminPrincipal()));

        assertEquals("Khách hàng không ở trạng thái chờ duyệt", e.getMessage());
        assertEquals(TrangThaiDuyet.CHO_DUYET, khachHang.getTrangThaiDuyet());
    }

    @Test
    void shouldQueryOnlyChoDuyetSortedByIdAscWhenGetDanhSachChoDuyet() {
        Pageable yeuCau = PageRequest.of(1, 5, Sort.by(Sort.Direction.DESC, "hoTen"));
        KhachHang khachHang = khachHang(12L, true, TrangThaiDuyet.CHO_DUYET);
        khachHang.setHoTen("Nguyễn Văn An");
        khachHang.setSoDienThoai("0912345678");
        khachHang.setEmail("an@example.com");
        khachHang.setSoCccd("001234567890");
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, true)));
        when(khachHangRepository.findByLaKhBanTrueAndTrangThaiDuyet(eq(TrangThaiDuyet.CHO_DUYET), any(Pageable.class)))
                .thenAnswer(call -> new PageImpl<>(List.of(khachHang), call.getArgument(1), 6));

        PageResponse<KhachHangChoDuyetResponse> response = khachHangDuyetService
                .getDanhSachKhachHangChoDuyet(yeuCau, adminPrincipal());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(khachHangRepository).findByLaKhBanTrueAndTrangThaiDuyet(eq(TrangThaiDuyet.CHO_DUYET), captor.capture());
        assertEquals(1, captor.getValue().getPageNumber());
        assertEquals(5, captor.getValue().getPageSize());
        assertEquals(Sort.by(Sort.Direction.ASC, "id"), captor.getValue().getSort());
        assertEquals(1, response.content().size());
        assertEquals(new KhachHangChoDuyetResponse(
                12L, "KH012", "Nguyễn Văn An", "0912345678", "an@example.com", "001234567890", null),
                response.content().get(0));
        assertEquals(6, response.totalElements());
    }

    @Test
    void shouldRejectSoftDeletedAdminAccount() {
        TaiKhoan deletedAdmin = adminTaiKhoan(1L, true);
        deletedAdmin.getNhanVien().setDeletedAt(LocalDateTime.now());
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(deletedAdmin));

        assertThrows(NotFoundException.class, () -> khachHangDuyetService
                .getDanhSachKhachHangChoDuyet(PageRequest.of(0, 10), adminPrincipal()));
        assertThrows(NotFoundException.class, () -> khachHangDuyetService
                .approveKhachHang(12L, adminPrincipal()));
        verify(khachHangRepository, never()).findByLaKhBanTrueAndTrangThaiDuyet(any(), any());
        verify(khachHangRepository, never()).findForUpdateById(any());
    }

    @Test
    void shouldRejectDemotedAdminAccountInDb() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(adminTaiKhoan(1L, false)));

        BusinessException listEx = assertThrows(BusinessException.class, () -> khachHangDuyetService
                .getDanhSachKhachHangChoDuyet(PageRequest.of(0, 10), adminPrincipal()));
        BusinessException approveEx = assertThrows(BusinessException.class, () -> khachHangDuyetService
                .approveKhachHang(12L, adminPrincipal()));

        assertEquals(HttpStatus.FORBIDDEN, listEx.getStatus());
        assertEquals(HttpStatus.FORBIDDEN, approveEx.getStatus());
        verify(khachHangRepository, never()).findByLaKhBanTrueAndTrangThaiDuyet(any(), any());
        verify(khachHangRepository, never()).findForUpdateById(any());
    }

    @Test
    void shouldRejectLockedAdminAccount() {
        TaiKhoan lockedAdmin = adminTaiKhoan(1L, true);
        lockedAdmin.setBiKhoa(true);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(lockedAdmin));

        BusinessException ex = assertThrows(BusinessException.class, () -> khachHangDuyetService
                .getDanhSachKhachHangChoDuyet(PageRequest.of(0, 10), adminPrincipal()));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(khachHangRepository, never()).findByLaKhBanTrueAndTrangThaiDuyet(any(), any());
    }

    private static KhachHang khachHang(Long id, boolean laKhBan, TrangThaiDuyet trangThaiDuyet) {
        KhachHang khachHang = new KhachHang();
        khachHang.setId(id);
        khachHang.setMaKh("KH012");
        khachHang.setLaKhBan(laKhBan);
        khachHang.setTrangThaiDuyet(trangThaiDuyet);
        return khachHang;
    }

    private static TaiKhoan adminTaiKhoan(Long id, boolean laAdmin) {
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
}
