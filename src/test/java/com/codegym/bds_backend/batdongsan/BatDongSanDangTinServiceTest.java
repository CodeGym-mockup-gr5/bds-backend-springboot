package com.codegym.bds_backend.batdongsan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanResponse;
import com.codegym.bds_backend.batdongsan.dto.HinhAnhBdsDto;
import com.codegym.bds_backend.batdongsan.dto.ThemBatDongSanRequest;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class BatDongSanDangTinServiceTest {

    @Mock
    private BatDongSanRepository batDongSanRepository;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private BatDongSanDangTinService batDongSanDangTinService;

    private KhachHang khachHang;
    private ThemBatDongSanRequest request;

    @BeforeEach
    void setUp() {
        khachHang = new KhachHang();
        khachHang.setId(10L);
        khachHang.setMaKh("KH010");
        khachHang.setHoTen("Nguyễn Văn An");
        khachHang.setLaKhMua(false);
        khachHang.setLaKhBan(false);
        khachHang.setSoCccd("001090000010");

        List<HinhAnhBdsDto> hinhAnh = List.of(
                new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1));

        request = new ThemBatDongSanRequest(
                10L,
                LoaiBds.NHA_O,
                "Số 25 ngõ 120 phố Thái Thịnh, Đống Đa, Hà Nội",
                ViTri.TRUNG_TAM,
                Huong.DONG_NAM,
                new BigDecimal("75.00"),
                new BigDecimal("17800000000"),
                "Sổ đỏ chính chủ",
                "Nhà mới xây đẹp",
                hinhAnh,
                null,
                null, null);
    }

    @Test
    void shouldCreateBatDongSanWhenKhachHangDaDuyet() {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        JwtPrincipal principal = new JwtPrincipal(1L, "khachhang1", List.of("ROLE_KHACH_HANG"));
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setKhachHang(khachHang);

        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoan));
        when(batDongSanRepository.saveAndFlush(any(BatDongSan.class))).thenAnswer(invocation -> {
            BatDongSan bds = invocation.getArgument(0);
            bds.setId(100L);
            return bds;
        });

        BatDongSanResponse response = batDongSanDangTinService.createBatDongSan(principal, request);

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals("BDS100", response.maBds());
        assertEquals(TinhTrangBds.CO_SAN, response.tinhTrang());
        assertEquals(new BigDecimal("237333333"), response.giaM2());
        assertTrue(khachHang.isLaKhBan());
        assertEquals(1, response.danhSachHinhAnh().size());
        assertNull(response.viDo());
        assertNull(response.kinhDo());
        verify(eventPublisher).publishEvent(any(BatDongSanDangTinEvent.class));
    }

    @Test
    void shouldSaveAndReturnCoordinatesWhenBothProvided() {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        stubTaiKhoanKhachHang();

        ThemBatDongSanRequest reqCoToaDo = new ThemBatDongSanRequest(
                null,
                LoaiBds.NHA_O,
                "Số 17 Nguyễn Văn Linh, Hải Châu, Đà Nẵng",
                ViTri.TRUNG_TAM,
                Huong.DONG_NAM,
                new BigDecimal("75.00"),
                new BigDecimal("3900000000"),
                "Sổ hồng riêng",
                null,
                List.of(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1)),
                new BigDecimal("16.0604200"),
                new BigDecimal("108.2156800"), null);

        when(batDongSanRepository.saveAndFlush(any(BatDongSan.class))).thenAnswer(invocation -> {
            BatDongSan bds = invocation.getArgument(0);
            bds.setId(106L);
            return bds;
        });

        BatDongSanResponse response = batDongSanDangTinService.createBatDongSan(khachHangPrincipal(), reqCoToaDo);

        assertEquals(new BigDecimal("16.0604200"), response.viDo());
        assertEquals(new BigDecimal("108.2156800"), response.kinhDo());
    }

    @Test
    void shouldThrowBadRequestWhenOnlyViDoOrOnlyKinhDoProvided() {
        ThemBatDongSanRequest onlyViDo = new ThemBatDongSanRequest(
                10L,
                LoaiBds.DAT,
                "Đà Nẵng",
                ViTri.TRUNG_TAM,
                Huong.NAM,
                new BigDecimal("100.00"),
                new BigDecimal("2000000000"),
                null,
                null,
                List.of(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1)),
                new BigDecimal("16.0604200"),
                null, null);

        ThemBatDongSanRequest onlyKinhDo = new ThemBatDongSanRequest(
                10L,
                LoaiBds.DAT,
                "Đà Nẵng",
                ViTri.TRUNG_TAM,
                Huong.NAM,
                new BigDecimal("100.00"),
                new BigDecimal("2000000000"),
                null,
                null,
                List.of(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1)),
                null,
                new BigDecimal("108.2156800"), null);

        JwtPrincipal staffPrincipal = new JwtPrincipal(2L, "nhanvien1", List.of("ROLE_NHAN_VIEN"));

        BadRequestException missingKinhDoEx = assertThrows(BadRequestException.class,
                () -> batDongSanDangTinService.createBatDongSan(staffPrincipal, onlyViDo));
        assertEquals("kinhDo", missingKinhDoEx.getErrors().get(0).field());
        assertEquals("Vui lòng cung cấp đầy đủ cả vĩ độ và kinh độ", missingKinhDoEx.getMessage());

        BadRequestException missingViDoEx = assertThrows(BadRequestException.class,
                () -> batDongSanDangTinService.createBatDongSan(staffPrincipal, onlyKinhDo));
        assertEquals("viDo", missingViDoEx.getErrors().get(0).field());
        assertEquals("Vui lòng cung cấp đầy đủ cả vĩ độ và kinh độ", missingViDoEx.getMessage());

        verify(khachHangRepository, never()).findById(any());
        verify(taiKhoanRepository, never()).findWithChuSoHuuById(any());
        verify(batDongSanRepository, never()).saveAndFlush(any(BatDongSan.class));
    }

    @Test
    void shouldThrowForbiddenWhenKhachHangChuaDangKyBan() {
        khachHang.setLaKhBan(false);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        stubTaiKhoanKhachHang();

        BusinessException e = assertThrows(BusinessException.class,
                () -> batDongSanDangTinService.createBatDongSan(khachHangPrincipal(), request));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        assertEquals("Tài khoản chưa đăng ký đăng tin bán. Vui lòng gửi yêu cầu đăng tin để Admin duyệt",
                e.getMessage());
        verify(batDongSanRepository, never()).saveAndFlush(any(BatDongSan.class));
        verify(eventPublisher, never()).publishEvent(any(BatDongSanDangTinEvent.class));
    }

    @Test
    void shouldThrowForbiddenWhenKhachHangChoDuyet() {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.CHO_DUYET);
        stubTaiKhoanKhachHang();

        BusinessException e = assertThrows(BusinessException.class,
                () -> batDongSanDangTinService.createBatDongSan(khachHangPrincipal(), request));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        assertEquals("Tài khoản đang chờ Admin duyệt để đăng tin bán", e.getMessage());
        verify(batDongSanRepository, never()).saveAndFlush(any(BatDongSan.class));
        verify(eventPublisher, never()).publishEvent(any(BatDongSanDangTinEvent.class));
    }

    @Test
    void shouldPreserveImageOrderWhenThuTuIsZeroOrNegative() {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        JwtPrincipal principal = new JwtPrincipal(1L, "khachhang1", List.of("ROLE_KHACH_HANG"));
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setKhachHang(khachHang);

        List<HinhAnhBdsDto> hinhAnhKhongThuTu = new ArrayList<>();
        hinhAnhKhongThuTu.add(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/img1.jpg", 0));
        hinhAnhKhongThuTu.add(null);
        hinhAnhKhongThuTu.add(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/img2.jpg", 0));

        ThemBatDongSanRequest req = new ThemBatDongSanRequest(
                null,
                LoaiBds.NHA_O,
                "Địa chỉ",
                ViTri.TRUNG_TAM,
                Huong.DONG,
                new BigDecimal("50.00"),
                new BigDecimal("1000000000"),
                null,
                null,
                hinhAnhKhongThuTu,
                null,
                null, null);

        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoan));
        when(batDongSanRepository.saveAndFlush(any(BatDongSan.class))).thenAnswer(invocation -> {
            BatDongSan bds = invocation.getArgument(0);
            bds.setId(105L);
            return bds;
        });

        BatDongSanResponse response = batDongSanDangTinService.createBatDongSan(principal, req);

        assertEquals(2, response.danhSachHinhAnh().size());
        assertEquals(1, response.danhSachHinhAnh().get(0).thuTu());
        assertEquals(2, response.danhSachHinhAnh().get(1).thuTu());
    }

    @Test
    void shouldCreateBatDongSanAndApproveKhachHangWhenNhanVienDangThayKhachChoDuyet() {
        khachHang.setLaKhBan(false);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.CHO_DUYET);
        JwtPrincipal principal = new JwtPrincipal(2L, "nhanvien1", List.of("ROLE_NHAN_VIEN"));

        when(khachHangRepository.findById(10L)).thenReturn(Optional.of(khachHang));
        when(batDongSanRepository.saveAndFlush(any(BatDongSan.class))).thenAnswer(invocation -> {
            BatDongSan bds = invocation.getArgument(0);
            bds.setId(101L);
            return bds;
        });

        BatDongSanResponse response = batDongSanDangTinService.createBatDongSan(principal, request);

        assertNotNull(response);
        assertEquals(101L, response.id());
        assertEquals("BDS101", response.maBds());
        assertTrue(khachHang.isLaKhBan());
        assertEquals(TrangThaiDuyet.DA_DUYET, khachHang.getTrangThaiDuyet());
        verify(eventPublisher).publishEvent(any(BatDongSanDangTinEvent.class));
    }

    @Test
    void shouldCreateBatDongSanWhenAdminDangThayKhachChuaDangKyBan() {
        khachHang.setLaKhBan(false);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        JwtPrincipal principal = new JwtPrincipal(3L, "admin", List.of("ROLE_NHAN_VIEN", "ROLE_ADMIN"));

        when(khachHangRepository.findById(10L)).thenReturn(Optional.of(khachHang));
        when(batDongSanRepository.saveAndFlush(any(BatDongSan.class))).thenAnswer(invocation -> {
            BatDongSan bds = invocation.getArgument(0);
            bds.setId(102L);
            return bds;
        });

        BatDongSanResponse response = batDongSanDangTinService.createBatDongSan(principal, request);

        assertEquals("BDS102", response.maBds());
        assertTrue(khachHang.isLaKhBan());
        assertEquals(TrangThaiDuyet.DA_DUYET, khachHang.getTrangThaiDuyet());
        verify(eventPublisher).publishEvent(any(BatDongSanDangTinEvent.class));
    }

    @Test
    void shouldApproveAndClearLyDoTuChoiWhenNhanVienDangThayKhachBiTuChoi() {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.TU_CHOI);
        khachHang.setLyDoTuChoi("Số CCCD không khớp với giấy tờ");
        JwtPrincipal principal = new JwtPrincipal(2L, "nhanvien1", List.of("ROLE_NHAN_VIEN"));

        when(khachHangRepository.findById(10L)).thenReturn(Optional.of(khachHang));
        when(batDongSanRepository.saveAndFlush(any(BatDongSan.class))).thenAnswer(invocation -> {
            BatDongSan bds = invocation.getArgument(0);
            bds.setId(103L);
            return bds;
        });

        batDongSanDangTinService.createBatDongSan(principal, request);

        assertEquals(TrangThaiDuyet.DA_DUYET, khachHang.getTrangThaiDuyet());
        assertNull(khachHang.getLyDoTuChoi());
    }

    @Test
    void shouldThrowBadRequestWhenNhanVienDangThayKhachChuaCoCccd() {
        khachHang.setSoCccd(null);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        JwtPrincipal principal = new JwtPrincipal(2L, "nhanvien1", List.of("ROLE_NHAN_VIEN"));
        when(khachHangRepository.findById(10L)).thenReturn(Optional.of(khachHang));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> batDongSanDangTinService.createBatDongSan(principal, request));

        assertEquals("soCccd", e.getErrors().get(0).field());
        assertEquals("Khách bán cần có số CCCD", e.getMessage());
        assertFalse(khachHang.isLaKhBan());
        verify(batDongSanRepository, never()).saveAndFlush(any(BatDongSan.class));
        verify(eventPublisher, never()).publishEvent(any(BatDongSanDangTinEvent.class));
    }

    @Test
    void shouldThrowForbiddenWhenKhachHangBiTuChoi() {
        khachHang.setLaKhBan(true);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.TU_CHOI);
        stubTaiKhoanKhachHang();

        BusinessException e = assertThrows(BusinessException.class,
                () -> batDongSanDangTinService.createBatDongSan(khachHangPrincipal(), request));

        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        assertEquals("Yêu cầu đăng tin bán đã bị từ chối. Vui lòng cập nhật thông tin và gửi lại yêu cầu",
                e.getMessage());
        verify(batDongSanRepository, never()).saveAndFlush(any(BatDongSan.class));
    }

    @Test
    void shouldThrowBadRequestExceptionWhenStaffDoesNotProvideKhachHangId() {
        JwtPrincipal principal = new JwtPrincipal(2L, "nhanvien1", List.of("ROLE_NHAN_VIEN"));
        ThemBatDongSanRequest requestKhongKhachHang = new ThemBatDongSanRequest(
                null,
                LoaiBds.NHA_O,
                "Địa chỉ",
                ViTri.TRUNG_TAM,
                Huong.DONG,
                new BigDecimal("50.00"),
                new BigDecimal("1000000000"),
                null,
                null,
                List.of(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1)),
                null,
                null, null);

        assertThrows(BadRequestException.class,
                () -> batDongSanDangTinService.createBatDongSan(principal, requestKhongKhachHang));
    }

    @Test
    void shouldThrowNotFoundExceptionWhenKhachHangNotFoundForStaff() {
        JwtPrincipal principal = new JwtPrincipal(2L, "nhanvien1", List.of("ROLE_NHAN_VIEN"));
        when(khachHangRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> batDongSanDangTinService.createBatDongSan(principal, request));
    }

    @Test
    void shouldThrowNotFoundExceptionWhenKhachHangNotFoundForCustomerAccount() {
        JwtPrincipal principal = new JwtPrincipal(1L, "khachhang1", List.of("ROLE_KHACH_HANG"));
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setKhachHang(null);

        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoan));

        assertThrows(NotFoundException.class,
                () -> batDongSanDangTinService.createBatDongSan(principal, request));
    }

    @Test
    void shouldGetDanhSachBatDongSanMoiDangSuccessfully() {
        BatDongSan bds = new BatDongSan();
        bds.setId(301L);
        bds.setMaBds("BDS301");
        bds.setKhachHang(khachHang);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi("Địa chỉ");
        bds.setViTri(ViTri.TRUNG_TAM);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal("100.00"));
        bds.setGia(new BigDecimal("2000000000"));
        bds.setTinhTrang(TinhTrangBds.CO_SAN);

        Pageable pageable = PageRequest.of(0, 10);
        Page<BatDongSan> page = new PageImpl<>(List.of(bds), pageable, 1);

        when(batDongSanRepository.findAllByOrderByNgayDangDescIdDesc(pageable)).thenReturn(page);

        PageResponse<BatDongSanResponse> response = batDongSanDangTinService.getDanhSachBatDongSanMoiDang(pageable);

        assertNotNull(response);
        assertEquals(1, response.content().size());
        assertEquals("BDS301", response.content().get(0).maBds());
    }

    private static JwtPrincipal khachHangPrincipal() {
        return new JwtPrincipal(1L, "khachhang1", List.of("ROLE_KHACH_HANG"));
    }

    private void stubTaiKhoanKhachHang() {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setKhachHang(khachHang);
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoan));
    }
}
