package com.codegym.bds_backend.batdongsan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLyItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLySearchRequest;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.FieldErrorItem;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class BatDongSanQuanLyServiceTest {

    @Mock
    private BatDongSanRepository batDongSanRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    private BatDongSanQuanLyService batDongSanQuanLyService;

    @BeforeEach
    void setUp() {
        batDongSanQuanLyService = new BatDongSanQuanLyService(
                batDongSanRepository,
                taiKhoanRepository,
                new BatDongSanProperties(10, 100),
                null,
                new BatDongSanMapper(),
                mock(ApplicationEventPublisher.class));
    }

    @Test
    void shouldReturnPagedListWithDefaultSortForStaff() {
        when(taiKhoanRepository.findWithChuSoHuuById(10L)).thenReturn(Optional.of(taiKhoanNhanVien(10L, false)));
        BatDongSan bds1 = batDongSan(301L, "BDS301", 201L, "KH201", "Nguyễn Văn An", TinhTrangBds.DA_BAN);
        BatDongSan bds2 = batDongSan(304L, " ", 204L, " ", "Trần Thị Bình", TinhTrangBds.CO_SAN);
        Page<BatDongSan> page = new PageImpl<>(List.of(bds1, bds2), PageRequest.of(0, 10), 2);
        when(batDongSanRepository.findAll(ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(page);

        BatDongSanQuanLySearchRequest request = new BatDongSanQuanLySearchRequest(
                "BDS", "KH", Set.of(TinhTrangBds.CO_SAN, TinhTrangBds.DA_BAN),
                null, null, null, null, null, null, null, null, null, null);
        PageResponse<BatDongSanQuanLyItemResponse> result =
                batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(10L, request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(batDongSanRepository).findAll(
                ArgumentMatchers.<Specification<BatDongSan>>any(), pageableCaptor.capture());

        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageableCaptor.getValue().getSort())
                .containsExactly(Sort.Order.desc("ngayDang"), Sort.Order.desc("id"));
        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.content().get(0).maBds()).isEqualTo("BDS301");
        assertThat(result.content().get(0).maKh()).isEqualTo("KH201");
        assertThat(result.content().get(1).maBds()).isEqualTo("BDS304");
        assertThat(result.content().get(1).maKh()).isEqualTo("KH204");
    }

    @Test
    void shouldSupportCustomPagingAndSort() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));
        when(batDongSanRepository.findAll(ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(1, 20)));

        BatDongSanQuanLySearchRequest request =
                quanLyRequest(1, 20, "maBds,asc");
        batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(1L, request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(batDongSanRepository).findAll(
                ArgumentMatchers.<Specification<BatDongSan>>any(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageableCaptor.getValue().getSort())
                .containsExactly(Sort.Order.asc("maBds"), Sort.Order.desc("id"));
    }

    @Test
    void shouldRejectInvalidPageSizeAndSort() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));

        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                1L, quanLyRequest(-1, 10, null)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                1L, quanLyRequest(0, 101, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Kích thước trang tối đa là 100");
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                1L, quanLyRequest(0, 10, "gia,asc")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Tiêu chí sắp xếp không hợp lệ");
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                1L, quanLyRequest(0, 10, "maBds,up")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void shouldRejectWhenDienTichTuGreaterThanDienTichDen() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));

        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(1L,
                quanLyRequestTheoKhoang(new BigDecimal("200"), new BigDecimal("100"), null, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Khoảng diện tích không hợp lệ")
                .extracting(e -> ((BadRequestException) e).getErrors())
                .isEqualTo(List.of(new FieldErrorItem("dienTichDen", "Khoảng diện tích không hợp lệ")));
        verify(batDongSanRepository, never())
                .findAll(ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class));
    }

    @Test
    void shouldRejectWhenGiaTuGreaterThanGiaDen() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));

        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(1L,
                quanLyRequestTheoKhoang(null, null, new BigDecimal("5000000000"), new BigDecimal("1000000000"))))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Khoảng giá không hợp lệ")
                .extracting(e -> ((BadRequestException) e).getErrors())
                .isEqualTo(List.of(new FieldErrorItem("giaDen", "Khoảng giá không hợp lệ")));
        verify(batDongSanRepository, never())
                .findAll(ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class));
    }

    @Test
    void shouldAcceptEqualFromAndToRange() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));
        when(batDongSanRepository.findAll(ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(0, 10)));

        PageResponse<BatDongSanQuanLyItemResponse> result = batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                1L, quanLyRequestTheoKhoang(
                        new BigDecimal("100"), new BigDecimal("100"),
                        new BigDecimal("3000000000"), new BigDecimal("3000000000")));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void shouldMapLoaiBdsDienTichAndGiaInItemResponse() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));
        BatDongSan bds = batDongSan(301L, "BDS301", 201L, "KH201", "Nguyễn Văn An", TinhTrangBds.CO_SAN);
        bds.setLoaiBds(LoaiBds.DAT);
        bds.setDienTich(new BigDecimal("125.50"));
        bds.setGia(new BigDecimal("4500000000"));
        when(batDongSanRepository.findAll(ArgumentMatchers.<Specification<BatDongSan>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(bds), PageRequest.of(0, 10), 1));

        BatDongSanQuanLyItemResponse item = batDongSanQuanLyService
                .findDanhSachBatDongSanQuanLy(1L, quanLyRequest(0, 10, null))
                .content().get(0);

        assertThat(item.loaiBds()).isEqualTo(LoaiBds.DAT);
        assertThat(item.dienTich()).isEqualByComparingTo("125.50");
        assertThat(item.gia()).isEqualByComparingTo("4500000000");
    }

    @Test
    void shouldRejectUnauthorizedOrLockedOrCustomerAccountWhenListing() {
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        when(taiKhoanRepository.findWithChuSoHuuById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(99L, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        TaiKhoan khoa = taiKhoanNhanVien(2L, false);
        khoa.setBiKhoa(true);
        when(taiKhoanRepository.findWithChuSoHuuById(2L)).thenReturn(Optional.of(khoa));
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(2L, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);

        TaiKhoan khachHang = new TaiKhoan();
        khachHang.setId(3L);
        KhachHang kh = new KhachHang();
        kh.setId(201L);
        khachHang.setKhachHang(kh);
        when(taiKhoanRepository.findWithChuSoHuuById(3L)).thenReturn(Optional.of(khachHang));
        assertThatThrownBy(() -> batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(3L, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldSoftDeleteAvailablePropertyWithoutTransactionsWhenAdminRequests() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));
        BatDongSan bds = batDongSan(304L, "BDS304", 204L, "KH204", "Trần Bình", TinhTrangBds.CO_SAN);
        when(batDongSanRepository.findByIdForUpdate(304L)).thenReturn(Optional.of(bds));
        when(batDongSanRepository.existsGiaoDichByBatDongSanIdAndTinhTrang(304L, TinhTrangGiaoDich.DANG_XU_LY))
                .thenReturn(false);
        when(batDongSanRepository.existsGiaoDichByBatDongSanId(304L)).thenReturn(false);
        when(batDongSanRepository.softDeleteById(eq(304L), any(LocalDateTime.class))).thenReturn(1);

        batDongSanQuanLyService.deleteBatDongSan(1L, 304L);

        verify(batDongSanRepository).findByIdForUpdate(304L);
        verify(batDongSanRepository, never()).findById(any());
        verify(batDongSanRepository).softDeleteById(eq(304L), any(LocalDateTime.class));
        verify(batDongSanRepository, never()).delete(any(BatDongSan.class));
    }

    @Test
    void shouldUsePessimisticWriteLockWhenFindingPropertyForUpdate() throws NoSuchMethodException {
        var method = BatDongSanRepository.class.getMethod("findByIdForUpdate", Long.class);
        var lock = method.getAnnotation(org.springframework.data.jpa.repository.Lock.class);
        assertThat(lock).isNotNull();
        assertThat(lock.value()).isEqualTo(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    }

    @Test
    void shouldRejectDeleteWhenCallerIsStaffNotAdmin() {
        when(taiKhoanRepository.findWithChuSoHuuById(10L)).thenReturn(Optional.of(taiKhoanNhanVien(10L, false)));

        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(10L, 304L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
        verify(batDongSanRepository, never()).findByIdForUpdate(any());
        verify(batDongSanRepository, never()).softDeleteById(any(), any());
    }

    @Test
    void shouldThrowNotFoundWhenDeletingMissingProperty() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));
        when(batDongSanRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(1L, 999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Không tìm thấy bất động sản");
    }

    @Test
    void shouldRejectDeleteWhenPropertyIsSoldOrHasTransactions() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanNhanVien(1L, true)));

        BatDongSan daBan = batDongSan(301L, "BDS301", 201L, "KH201", "An", TinhTrangBds.DA_BAN);
        when(batDongSanRepository.findByIdForUpdate(301L)).thenReturn(Optional.of(daBan));
        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(1L, 301L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessage("Không thể xóa bất động sản đã bán");

        BatDongSan coSan = batDongSan(304L, "BDS304", 204L, "KH204", "Bình", TinhTrangBds.CO_SAN);
        when(batDongSanRepository.findByIdForUpdate(304L)).thenReturn(Optional.of(coSan));
        when(batDongSanRepository.existsGiaoDichByBatDongSanIdAndTinhTrang(304L, TinhTrangGiaoDich.DANG_XU_LY))
                .thenReturn(true);
        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(1L, 304L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessage("Không thể xóa bất động sản đang có giao dịch xử lý");

        when(batDongSanRepository.existsGiaoDichByBatDongSanIdAndTinhTrang(304L, TinhTrangGiaoDich.DANG_XU_LY))
                .thenReturn(false);
        when(batDongSanRepository.existsGiaoDichByBatDongSanId(304L)).thenReturn(true);
        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(1L, 304L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessage("Không thể xóa bất động sản đã có lịch sử giao dịch");

        verify(batDongSanRepository, never()).softDeleteById(any(), any());
    }

    private static BatDongSanQuanLySearchRequest quanLyRequest(Integer page, Integer size, String sort) {
        return new BatDongSanQuanLySearchRequest(
                null, null, null, null, null, null, null, null, null, null, page, size, sort);
    }

    private static BatDongSanQuanLySearchRequest quanLyRequestTheoKhoang(
            BigDecimal dienTichTu, BigDecimal dienTichDen, BigDecimal giaTu, BigDecimal giaDen) {
        return new BatDongSanQuanLySearchRequest(
                null, null, null, null, null, null, dienTichTu, dienTichDen, giaTu, giaDen, 0, 10, null);
    }

    private static TaiKhoan taiKhoanNhanVien(Long id, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setId(id + 100);
        nv.setLaAdmin(laAdmin);
        TaiKhoan tk = new TaiKhoan();
        tk.setId(id);
        tk.setNhanVien(nv);
        return tk;
    }

    private static BatDongSan batDongSan(
            Long id, String maBds, Long khachHangId, String maKh, String tenChu, TinhTrangBds tinhTrang) {
        KhachHang kh = new KhachHang();
        kh.setId(khachHangId);
        kh.setMaKh(maKh);
        kh.setHoTen(tenChu);
        BatDongSan bds = new BatDongSan();
        bds.setId(id);
        bds.setMaBds(maBds);
        bds.setKhachHang(kh);
        bds.setTinhTrang(tinhTrang);
        bds.setNgayDang(LocalDate.of(2026, 11, 20));
        return bds;
    }
}
