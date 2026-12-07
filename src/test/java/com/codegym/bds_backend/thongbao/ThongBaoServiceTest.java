package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.thongbao.dto.CreateThongBaoRequest;
import com.codegym.bds_backend.thongbao.dto.DanhDauTatCaDaDocResponse;
import com.codegym.bds_backend.thongbao.dto.SoChuaDocResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoCuaToiResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoPublicResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoResponse;
import com.codegym.bds_backend.thongbao.dto.UpdateThongBaoRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ThongBaoServiceTest {
    @Mock
    private ThongBaoRepository thongBaoRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private ThongBaoNguoiDungRepository thongBaoNguoiDungRepository;

    @InjectMocks
    private ThongBaoService thongBaoService;

    private NhanVien nhanVien;
    private ThongBao thongBao;

    @BeforeEach
    void setUp() {
        nhanVien = new NhanVien();
        nhanVien.setId(101L);
        nhanVien.setHoTen("Nguyễn Thành Long");

        thongBao = new ThongBao();
        thongBao.setId(1L);
        thongBao.setTenThongBao("Thông báo lễ Quốc khánh");
        thongBao.setNoiDung("Nghỉ lễ theo lịch nhà nước");
        thongBao.setNgay(LocalDate.of(2026, 9, 2));
        thongBao.setNguoiTao(nhanVien);
    }

    @Test
    void findThongBao_coKetQua_traVePageResponse() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ThongBao> page = new PageImpl<>(List.of(thongBao), pageable, 1);
        when(thongBaoRepository.findAllByOrderByNgayDescIdDesc(pageable)).thenReturn(page);

        PageResponse<ThongBaoResponse> response = thongBaoService.findThongBao(pageable);

        assertEquals(1, response.content().size());
        assertEquals("Thông báo lễ Quốc khánh", response.content().get(0).tenThongBao());
        assertEquals("Nguyễn Thành Long", response.content().get(0).nguoiTaoTen());
    }

    @Test
    void findTopThongBaoMoiNhat_traVeDanhSachPublicResponse() {
        Pageable pageable = PageRequest.of(0, 5);
        Page<ThongBao> page = new PageImpl<>(List.of(thongBao), pageable, 1);
        when(thongBaoRepository.findAllByOrderByNgayDescIdDesc(pageable)).thenReturn(page);

        List<ThongBaoPublicResponse> result = thongBaoService.findTopThongBaoMoiNhat(5);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        assertEquals("Thông báo lễ Quốc khánh", result.get(0).tenThongBao());
        assertEquals("Nghỉ lễ theo lịch nhà nước", result.get(0).noiDung());
    }

    @Test
    void findThongBaoById_tonTai_traVeChiTiet() {
        when(thongBaoRepository.findWithNguoiTaoById(1L)).thenReturn(Optional.of(thongBao));

        ThongBaoResponse response = thongBaoService.findThongBaoById(1L);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("Thông báo lễ Quốc khánh", response.tenThongBao());
    }

    @Test
    void findThongBaoById_khongTonTai_nemNotFoundException() {
        when(thongBaoRepository.findWithNguoiTaoById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> thongBaoService.findThongBaoById(999L));
    }

    @Test
    void createThongBao_hopLe_taoThanhCongVaTaoDongChuaXemChoTaiKhoanHoatDong() {
        TaiKhoan taiKhoanAdmin = new TaiKhoan();
        taiKhoanAdmin.setId(10L);
        taiKhoanAdmin.setNhanVien(nhanVien);

        KhachHang kh = new KhachHang();
        kh.setId(201L);
        TaiKhoan taiKhoanKhach = new TaiKhoan();
        taiKhoanKhach.setId(20L);
        taiKhoanKhach.setKhachHang(kh);

        CreateThongBaoRequest request = new CreateThongBaoRequest(
                LocalDate.of(2026, 9, 2), "Thông báo mới", "Nội dung chi tiết");

        when(taiKhoanRepository.findWithChuSoHuuById(10L)).thenReturn(Optional.of(taiKhoanAdmin));
        when(taiKhoanRepository.findAllDangHoatDong()).thenReturn(List.of(taiKhoanAdmin, taiKhoanKhach));
        when(thongBaoRepository.save(any(ThongBao.class))).thenAnswer(invocation -> {
            ThongBao tb = invocation.getArgument(0);
            tb.setId(2L);
            return tb;
        });

        ThongBaoResponse response = thongBaoService.createThongBao(request, 10L);

        assertNotNull(response);
        assertEquals(2L, response.id());
        assertEquals("Thông báo mới", response.tenThongBao());
        assertEquals(101L, response.nguoiTaoId());
        verify(thongBaoRepository).save(any(ThongBao.class));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ThongBaoNguoiDung>> captor = ArgumentCaptor.forClass(List.class);
        verify(thongBaoNguoiDungRepository).saveAll(captor.capture());
        List<ThongBaoNguoiDung> savedStatuses = captor.getValue();
        assertEquals(2, savedStatuses.size());
        assertTrue(savedStatuses.get(0).isDaXem());
        assertNotNull(savedStatuses.get(0).getXemLuc());
        assertFalse(savedStatuses.get(1).isDaXem());
        assertNull(savedStatuses.get(1).getXemLuc());
    }

    @Test
    void createThongBao_khongPhaiNhanVien_nemBusinessException() {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(10L);
        taiKhoan.setNhanVien(null);

        CreateThongBaoRequest request = new CreateThongBaoRequest(
                LocalDate.now(), "Tiêu đề", "Nội dung");

        when(taiKhoanRepository.findWithChuSoHuuById(10L)).thenReturn(Optional.of(taiKhoan));

        assertThrows(BusinessException.class, () -> thongBaoService.createThongBao(request, 10L));
    }

    @Test
    void updateThongBao_tonTai_capNhatThanhCong() {
        UpdateThongBaoRequest request = new UpdateThongBaoRequest(
                LocalDate.of(2026, 9, 3), "Tiêu đề cập nhật", "Nội dung mới");

        when(thongBaoRepository.findWithNguoiTaoById(1L)).thenReturn(Optional.of(thongBao));
        when(thongBaoRepository.save(any(ThongBao.class))).thenReturn(thongBao);

        ThongBaoResponse response = thongBaoService.updateThongBao(1L, request);

        assertEquals("Tiêu đề cập nhật", response.tenThongBao());
        assertEquals("Nội dung mới", response.noiDung());
        verify(thongBaoRepository).save(thongBao);
    }

    @Test
    void deleteThongBao_tonTai_xoaThanhCong() {
        when(thongBaoRepository.findById(1L)).thenReturn(Optional.of(thongBao));

        thongBaoService.deleteThongBao(1L);

        verify(thongBaoRepository).delete(thongBao);
    }

    @Test
    void deleteThongBao_khongTonTai_nemNotFoundVoiMessageQuyDinh() {
        when(thongBaoRepository.findById(999L)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(
                NotFoundException.class, () -> thongBaoService.deleteThongBao(999L));

        assertEquals("Không tồn tại dữ liệu để xóa", exception.getMessage());
    }

    @Test
    void findThongBaoCuaToi_traVePageThongBaoCuaToi() {
        ThongBaoNguoiDung tbnd = new ThongBaoNguoiDung();
        tbnd.setId(100L);
        tbnd.setThongBao(thongBao);
        tbnd.setDaXem(false);
        Pageable pageable = PageRequest.of(0, 10);
        when(thongBaoNguoiDungRepository.findByTaiKhoanId(20L, true, pageable))
                .thenReturn(new PageImpl<>(List.of(tbnd), pageable, 1));

        PageResponse<ThongBaoCuaToiResponse> result = thongBaoService.findThongBaoCuaToi(20L, true, pageable);

        assertEquals(1, result.content().size());
        assertEquals(1L, result.content().get(0).thongBaoId());
        assertFalse(result.content().get(0).daXem());
        assertEquals("Nguyễn Thành Long", result.content().get(0).tenNguoiTao());
    }

    @Test
    void countChuaDoc_traVeSoChuaDoc() {
        when(thongBaoNguoiDungRepository.countChuaDocByTaiKhoanId(20L)).thenReturn(3L);

        SoChuaDocResponse result = thongBaoService.countChuaDoc(20L);

        assertEquals(3L, result.soChuaDoc());
    }

    @Test
    void markDaDoc_chuaXem_capNhatDaXem() {
        ThongBaoNguoiDung tbnd = new ThongBaoNguoiDung();
        tbnd.setId(100L);
        tbnd.setThongBao(thongBao);
        tbnd.setDaXem(false);

        when(thongBaoNguoiDungRepository.findByThongBaoIdAndTaiKhoanId(1L, 20L)).thenReturn(Optional.of(tbnd));
        when(thongBaoNguoiDungRepository.save(any(ThongBaoNguoiDung.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ThongBaoCuaToiResponse result = thongBaoService.markDaDoc(1L, 20L);

        assertTrue(result.daXem());
        assertNotNull(result.xemLuc());
        verify(thongBaoNguoiDungRepository).save(tbnd);
    }

    @Test
    void markDaDoc_daXemRoi_idempotentKhongGhiDeXemLuc() {
        LocalDateTime cu = LocalDateTime.of(2026, 10, 1, 8, 0);
        ThongBaoNguoiDung tbnd = new ThongBaoNguoiDung();
        tbnd.setId(100L);
        tbnd.setThongBao(thongBao);
        tbnd.setDaXem(true);
        tbnd.setXemLuc(cu);

        when(thongBaoNguoiDungRepository.findByThongBaoIdAndTaiKhoanId(1L, 20L)).thenReturn(Optional.of(tbnd));

        ThongBaoCuaToiResponse result = thongBaoService.markDaDoc(1L, 20L);

        assertTrue(result.daXem());
        assertEquals(cu, result.xemLuc());
        verify(thongBaoNguoiDungRepository, never()).save(any());
    }

    @Test
    void markDaDoc_khongTonTai_nemNotFoundException() {
        when(thongBaoNguoiDungRepository.findByThongBaoIdAndTaiKhoanId(999L, 20L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> thongBaoService.markDaDoc(999L, 20L));
    }

    @Test
    void markAllDaDoc_traVeSoDaCapNhat() {
        when(thongBaoNguoiDungRepository.markAllDaDocByTaiKhoanId(eq(20L), any(LocalDateTime.class))).thenReturn(4);

        DanhDauTatCaDaDocResponse result = thongBaoService.markAllDaDoc(20L);

        assertEquals(4, result.soDaCapNhat());
    }

    @Test
    void createThongBao_htmlDocHai_locAnToanTruocKhiLuu() {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(10L);
        taiKhoan.setNhanVien(nhanVien);

        CreateThongBaoRequest request = new CreateThongBaoRequest(
                LocalDate.of(2026, 9, 2),
                "Thông báo HTML",
                "<p><strong>Chào bạn</strong></p><script>alert(1)</script>");

        when(taiKhoanRepository.findWithChuSoHuuById(10L)).thenReturn(Optional.of(taiKhoan));
        when(taiKhoanRepository.findAllDangHoatDong()).thenReturn(List.of(taiKhoan));
        when(thongBaoRepository.save(any(ThongBao.class))).thenAnswer(invocation -> {
            ThongBao tb = invocation.getArgument(0);
            tb.setId(20L);
            return tb;
        });

        ThongBaoResponse response = thongBaoService.createThongBao(request, 10L);

        assertEquals("<p><strong>Chào bạn</strong></p>", response.noiDung());
    }

    @Test
    void createThongBao_rongSauKhiLocHtml_nemBadRequest() {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(10L);
        taiKhoan.setNhanVien(nhanVien);

        CreateThongBaoRequest request = new CreateThongBaoRequest(
                LocalDate.of(2026, 9, 2),
                "Thông báo rỗng",
                "<p><br></p><script>alert(1)</script>");

        when(taiKhoanRepository.findWithChuSoHuuById(10L)).thenReturn(Optional.of(taiKhoan));

        assertThrows(BadRequestException.class, () -> thongBaoService.createThongBao(request, 10L));
        verify(thongBaoRepository, never()).save(any());
    }

    @Test
    void updateThongBao_rongSauKhiLocHtml_nemBadRequest() {
        UpdateThongBaoRequest request = new UpdateThongBaoRequest(
                LocalDate.of(2026, 9, 3), "Tiêu đề", "<p>&nbsp;</p>");

        when(thongBaoRepository.findWithNguoiTaoById(1L)).thenReturn(Optional.of(thongBao));

        assertThrows(BadRequestException.class, () -> thongBaoService.updateThongBao(1L, request));
        verify(thongBaoRepository, never()).save(any());
    }

    @Test
    void findTopThongBaoMoiNhat_noiDungHtml_traVeChuThuan() {
        thongBao.setNoiDung("<p><strong>Lịch</strong> nghỉ lễ <em>toàn công ty</em></p>");
        Pageable pageable = PageRequest.of(0, 5);
        when(thongBaoRepository.findAllByOrderByNgayDescIdDesc(pageable))
                .thenReturn(new PageImpl<>(List.of(thongBao), pageable, 1));

        List<ThongBaoPublicResponse> result = thongBaoService.findTopThongBaoMoiNhat(5);

        assertEquals("Lịch nghỉ lễ toàn công ty", result.get(0).noiDung());
    }
}
