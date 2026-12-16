package com.codegym.bds_backend.nhucau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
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
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class NhuCauKhachHangServiceTest {
    private static final NhuCauKhachHangFilter KHONG_LOC = new NhuCauKhachHangFilter(null, null, null);

    @Mock
    private NhuCauRepository nhuCauRepository;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private NhuCauKhachHangService nhuCauKhachHangService;

    private KhachHang khachHang;
    private NhuCau nhuCau;

    @BeforeEach
    void setUp() {
        khachHang = new KhachHang();
        khachHang.setId(206L);
        khachHang.setMaKh("KH206");

        nhuCau = new NhuCau();
        nhuCau.setId(401L);
        nhuCau.setMaNc("NC401");
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(LoaiBds.DAT);
        nhuCau.setViTri(ViTri.TRUNG_TAM);
        nhuCau.setDienTichMin(new BigDecimal("70"));
        nhuCau.setDienTichMax(new BigDecimal("100"));
        nhuCau.setGiaMin(2_500_000_000L);
        nhuCau.setGiaMax(3_500_000_000L);
        nhuCau.setGhiChu("Gần trường học");
        lenient().when(khachHangRepository.findForUpdateById(any())).thenReturn(Optional.of(khachHang));
    }

    private TaiKhoan taiKhoanNhanVien() {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setNhanVien(new NhanVien());
        return taiKhoan;
    }

    private TaiKhoan taiKhoanKhachHang(KhachHang chuSoHuu) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(2L);
        taiKhoan.setKhachHang(chuSoHuu);
        return taiKhoan;
    }

    private void giaLapKetQuaTimKiem() {
        Page<NhuCau> ketQua = new PageImpl<>(List.of(nhuCau));
        when(nhuCauRepository.findAll(ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class)))
                .thenReturn(ketQua);
    }

    @Test
    void shouldFindNhuCauCuaKhachHangWhenNhanVienXem() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        PageResponse<NhuCauKhachHangResponse> ketQua =
                nhuCauKhachHangService.findNhuCauCuaKhachHang(1L, 206L, KHONG_LOC, 0, 10);

        assertEquals(1, ketQua.totalElements());
        NhuCauKhachHangResponse dong = ketQua.content().get(0);
        assertEquals("NC401", dong.maNc());
        assertEquals("KH206", dong.maKh());
        assertEquals(206L, dong.khachHangId());
        assertEquals(LoaiBds.DAT, dong.loaiBds());
        assertEquals(ViTri.TRUNG_TAM, dong.viTri());
        assertEquals(new BigDecimal("70"), dong.dienTichMin());
        assertEquals(new BigDecimal("100"), dong.dienTichMax());
        assertEquals(2_500_000_000L, dong.giaMin());
        assertEquals(3_500_000_000L, dong.giaMax());
    }

    @Test
    void shouldFindNhuCauCuaKhachHangWhenKhachXemCuaMinh() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        PageResponse<NhuCauKhachHangResponse> ketQua =
                nhuCauKhachHangService.findNhuCauCuaKhachHang(2L, 206L, KHONG_LOC, 0, 10);

        assertEquals(1, ketQua.content().size());
    }

    @Test
    void shouldThrowForbiddenWhenKhachXemNhuCauCuaNguoiKhac() {
        KhachHang nguoiKhac = new KhachHang();
        nguoiKhac.setId(207L);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(nguoiKhac)));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.findNhuCauCuaKhachHang(2L, 206L, KHONG_LOC, 0, 10));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
        verify(nhuCauRepository, never()).findAll(
                ArgumentMatchers.<Specification<NhuCau>>any(), any(Pageable.class));
    }

    @Test
    void shouldThrowNotFoundWhenKhachHangKhongTonTai() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.findNhuCauCuaKhachHang(1L, 999L, KHONG_LOC, 0, 10));
    }

    @Test
    void shouldThrowNotFoundWhenTaiKhoanKhongTonTai() {
        when(taiKhoanRepository.findWithChuSoHuuById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.findNhuCauCuaKhachHang(99L, 206L, KHONG_LOC, 0, 10));
    }

    @Test
    void shouldLimitSizeAndSortMoiNhatTruoc() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        nhuCauKhachHangService.findNhuCauCuaKhachHang(1L, 206L, KHONG_LOC, -3, 100000);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(nhuCauRepository).findAll(ArgumentMatchers.<Specification<NhuCau>>any(), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(50, pageable.getValue().getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getValue().getSort().getOrderFor("id").getDirection());
    }

    @Test
    void shouldUseSizeMacDinhWhenSizeKhongHopLe() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        nhuCauKhachHangService.findNhuCauCuaKhachHang(1L, 206L, KHONG_LOC, 0, 0);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(nhuCauRepository).findAll(ArgumentMatchers.<Specification<NhuCau>>any(), pageable.capture());
        assertEquals(10, pageable.getValue().getPageSize());
    }

    @Test
    void shouldFindNhuCauCuaToiWhenLaKhachHang() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        PageResponse<NhuCauKhachHangResponse> ketQua = nhuCauKhachHangService.findNhuCauCuaToi(
                2L, new NhuCauKhachHangFilter(LoaiBds.DAT, ViTri.TRUNG_TAM, new BigDecimal("80")), 0, 10);

        assertEquals("NC401", ketQua.content().get(0).maNc());
    }

    @Test
    void shouldThrowForbiddenWhenNhanVienGoiNhuCauCuaToi() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.findNhuCauCuaToi(1L, KHONG_LOC, 0, 10));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
    }

    @Test
    void shouldOnlyReturnDaDuyetWhenNhanVienThuongXemNhuCauCuaKhachHang() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        try (MockedStatic<NhuCauSpecification> spec = mockStatic(NhuCauSpecification.class, CALLS_REAL_METHODS)) {
            nhuCauKhachHangService.findNhuCauCuaKhachHang(1L, 206L, KHONG_LOC, 0, 10);

            spec.verify(() -> NhuCauSpecification.timNhuCauCuaKhachHang(
                    206L, KHONG_LOC, TrangThaiNhuCau.DA_DUYET));
        }
    }

    @Test
    void shouldReturnMoiTrangThaiWhenKhachXemCuaMinh() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapKetQuaTimKiem();

        try (MockedStatic<NhuCauSpecification> spec = mockStatic(NhuCauSpecification.class, CALLS_REAL_METHODS)) {
            nhuCauKhachHangService.findNhuCauCuaKhachHang(2L, 206L, KHONG_LOC, 0, 10);

            spec.verify(() -> NhuCauSpecification.timNhuCauCuaKhachHang(206L, KHONG_LOC, null));
        }
    }

    private static NhuCauRequest nhuCauRequest() {
        return new NhuCauRequest(LoaiBds.NHA_O, ViTri.NGOAI_O, new BigDecimal("60.5"), new BigDecimal("90"),
                3_000_000_000L, 4_000_000_000L, "  Gần chợ  ");
    }

    private void giaLapLuuNhuCau() {
        when(nhuCauRepository.saveAndFlush(any(NhuCau.class))).thenAnswer(invocation -> {
            NhuCau daLuu = invocation.getArgument(0);
            daLuu.setId(42L);
            return daLuu;
        });
    }

    @Test
    void shouldCreateNhuCauDaDuyetWhenKhachTaoChoMinh() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        giaLapLuuNhuCau();

        NhuCauKhachHangResponse ketQua = nhuCauKhachHangService.createNhuCauCuaToi(2L, nhuCauRequest());

        assertEquals("NC042", ketQua.maNc());
        assertEquals(TrangThaiNhuCau.DA_DUYET, ketQua.trangThai());
        assertEquals(206L, ketQua.khachHangId());
        assertEquals(new BigDecimal("60.5"), ketQua.dienTichMin());
        assertEquals("Gần chợ", ketQua.ghiChu());
        assertNull(ketQua.lyDoTuChoi());
    }

    @Test
    void shouldThrowForbiddenWhenNhanVienGoiTaoNhuCauCuaToi() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.createNhuCauCuaToi(1L, nhuCauRequest()));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
        verify(nhuCauRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldCreateNhuCauDaDuyetWhenNhanVienTaoChoKhach() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapLuuNhuCau();

        NhuCauKhachHangResponse ketQua =
                nhuCauKhachHangService.createNhuCauChoKhachHang(1L, 206L, nhuCauRequest());

        assertEquals("NC042", ketQua.maNc());
        assertEquals(TrangThaiNhuCau.DA_DUYET, ketQua.trangThai());
        assertEquals("KH206", ketQua.maKh());
    }

    @Test
    void shouldThrowNotFoundWhenTaoNhuCauChoKhachKhongTonTai() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(999L)).thenReturn(Optional.empty());

        NotFoundException loi = assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.createNhuCauChoKhachHang(1L, 999L, nhuCauRequest()));

        assertEquals("Không tìm thấy khách hàng", loi.getMessage());
        verify(nhuCauRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldResubmitNhuCauTuChoiVeDaDuyet() {
        nhuCau.setTrangThai(TrangThaiNhuCau.TU_CHOI);
        nhuCau.setLyDoTuChoi("Thiếu thông tin");
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(401L)).thenReturn(Optional.of(nhuCau));

        NhuCauKhachHangResponse ketQua = nhuCauKhachHangService.resubmitNhuCau(2L, 401L, nhuCauRequest());

        assertEquals(TrangThaiNhuCau.DA_DUYET, nhuCau.getTrangThai());
        assertNull(nhuCau.getLyDoTuChoi());
        assertEquals(LoaiBds.NHA_O, nhuCau.getLoaiBds());
        assertEquals(ViTri.NGOAI_O, nhuCau.getViTri());
        assertEquals(4_000_000_000L, nhuCau.getGiaMax());
        assertEquals("NC401", ketQua.maNc());
        assertEquals(TrangThaiNhuCau.DA_DUYET, ketQua.trangThai());
        assertNull(ketQua.lyDoTuChoi());
    }

    @Test
    void shouldThrowConflictWhenResubmitNhuCauChoDuyet() {
        kiemTraGuiLaiBiTuChoiVoiTrangThai(TrangThaiNhuCau.CHO_DUYET);
    }

    @Test
    void shouldThrowConflictWhenResubmitNhuCauDaDuyet() {
        kiemTraGuiLaiBiTuChoiVoiTrangThai(TrangThaiNhuCau.DA_DUYET);
    }

    private void kiemTraGuiLaiBiTuChoiVoiTrangThai(TrangThaiNhuCau trangThai) {
        nhuCau.setTrangThai(trangThai);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(401L)).thenReturn(Optional.of(nhuCau));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.resubmitNhuCau(2L, 401L, nhuCauRequest()));

        assertEquals(HttpStatus.CONFLICT, loi.getStatus());
        assertEquals("Chỉ sửa được nhu cầu bị từ chối", loi.getMessage());
        assertEquals(trangThai, nhuCau.getTrangThai());
        assertEquals(LoaiBds.DAT, nhuCau.getLoaiBds());
    }

    @Test
    void shouldThrowForbiddenWhenResubmitNhuCauCuaKhachKhac() {
        KhachHang nguoiKhac = new KhachHang();
        nguoiKhac.setId(207L);
        nhuCau.setTrangThai(TrangThaiNhuCau.TU_CHOI);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(nguoiKhac)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(401L)).thenReturn(Optional.of(nhuCau));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.resubmitNhuCau(2L, 401L, nhuCauRequest()));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
        assertEquals(TrangThaiNhuCau.TU_CHOI, nhuCau.getTrangThai());
    }

    @Test
    void shouldThrowNotFoundWhenResubmitNhuCauKhongTonTai() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(999L)).thenReturn(Optional.empty());

        NotFoundException loi = assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.resubmitNhuCau(2L, 999L, nhuCauRequest()));

        assertEquals("Không tìm thấy nhu cầu", loi.getMessage());
    }

    @Test
    void shouldBatLaKhMuaWhenNhanVienTaoNhuCauChoKhachChiBan() {
        khachHang.setLaKhBan(true);
        khachHang.setLaKhMua(false);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));
        when(khachHangRepository.findById(206L)).thenReturn(Optional.of(khachHang));
        giaLapLuuNhuCau();

        nhuCauKhachHangService.createNhuCauChoKhachHang(1L, 206L, nhuCauRequest());

        assertTrue(khachHang.isLaKhMua());
        assertTrue(khachHang.isLaKhBan());
    }

    @Test
    void shouldBatLaKhMuaWhenKhachChiBanTaoNhuCauChoMinh() {
        khachHang.setLaKhBan(true);
        khachHang.setLaKhMua(false);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        giaLapLuuNhuCau();

        nhuCauKhachHangService.createNhuCauCuaToi(2L, nhuCauRequest());

        assertTrue(khachHang.isLaKhMua());
    }

    @Test
    void shouldChanWhenNhanVienDaXoaMemTaoNhuCauChoKhach() {
        TaiKhoan taiKhoanDaXoa = taiKhoanNhanVien();
        taiKhoanDaXoa.getNhanVien().setDeletedAt(LocalDateTime.now());
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanDaXoa));

        assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.createNhuCauChoKhachHang(1L, 206L, nhuCauRequest()));

        verify(khachHangRepository, never()).findById(any());
        verify(nhuCauRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldThrowForbiddenWhenTaiKhoanKhachGoiTaoNhuCauChoKhach() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.createNhuCauChoKhachHang(2L, 206L, nhuCauRequest()));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
        assertFalse(khachHang.isLaKhMua());
        verify(nhuCauRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldDeleteNhuCauChoDuyetCuaToi() {
        kiemTraXoaNhuCauCuaToiVoiTrangThai(TrangThaiNhuCau.CHO_DUYET);
    }

    @Test
    void shouldDeleteNhuCauDaDuyetCuaToi() {
        kiemTraXoaNhuCauCuaToiVoiTrangThai(TrangThaiNhuCau.DA_DUYET);
    }

    @Test
    void shouldDeleteNhuCauTuChoiCuaToi() {
        kiemTraXoaNhuCauCuaToiVoiTrangThai(TrangThaiNhuCau.TU_CHOI);
    }

    private void kiemTraXoaNhuCauCuaToiVoiTrangThai(TrangThaiNhuCau trangThai) {
        nhuCau.setTrangThai(trangThai);
        khachHang.setLaKhMua(true);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(401L)).thenReturn(Optional.of(nhuCau));

        nhuCauKhachHangService.deleteNhuCau(2L, 401L);

        verify(nhuCauRepository).delete(nhuCau);
        assertTrue(khachHang.isLaKhMua());
    }

    @Test
    void shouldThrowNotFoundWhenXoaNhuCauKhongTonTai() {
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(999L)).thenReturn(Optional.empty());

        NotFoundException loi = assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.deleteNhuCau(2L, 999L));

        assertEquals("Không tìm thấy nhu cầu", loi.getMessage());
        verify(nhuCauRepository, never()).delete(any(NhuCau.class));
    }

    @Test
    void shouldThrowForbiddenWhenXoaNhuCauCuaKhachKhac() {
        KhachHang nguoiKhac = new KhachHang();
        nguoiKhac.setId(207L);
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(nguoiKhac)));
        when(nhuCauRepository.findForUpdateWithKhachHangById(401L)).thenReturn(Optional.of(nhuCau));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.deleteNhuCau(2L, 401L));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
        assertEquals("Bạn chỉ được xóa nhu cầu của chính mình", loi.getMessage());
        verify(nhuCauRepository, never()).delete(any(NhuCau.class));
    }

    @Test
    void shouldThrowNotFoundWhenXoaNhuCauKhiTaiKhoanKhongTonTai() {
        when(taiKhoanRepository.findWithChuSoHuuById(99L)).thenReturn(Optional.empty());

        NotFoundException loi = assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.deleteNhuCau(99L, 401L));

        assertEquals("Không tìm thấy tài khoản", loi.getMessage());
        verify(nhuCauRepository, never()).delete(any(NhuCau.class));
    }

    @Test
    void shouldThrowNotFoundWhenXoaNhuCauKhiKhachHangDaXoaMem() {
        khachHang.setDeletedAt(LocalDateTime.now());
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(taiKhoanKhachHang(khachHang)));

        NotFoundException loi = assertThrows(NotFoundException.class,
                () -> nhuCauKhachHangService.deleteNhuCau(2L, 401L));

        assertEquals("Không tìm thấy tài khoản", loi.getMessage());
        verify(nhuCauRepository, never()).delete(any(NhuCau.class));
    }

    @Test
    void shouldThrowForbiddenWhenNhanVienXoaNhuCauCuaToi() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien()));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> nhuCauKhachHangService.deleteNhuCau(1L, 401L));

        assertEquals(HttpStatus.FORBIDDEN, loi.getStatus());
        assertEquals("Chức năng này chỉ dành cho khách hàng", loi.getMessage());
        verify(nhuCauRepository, never()).delete(any(NhuCau.class));
    }
}
