package com.codegym.bds_backend.giaodich;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class GiaoDichServiceTest {

    private static final long TAI_KHOAN_ID = 7L;
    private static final long NHAN_VIEN_ID = 102L;

    @Mock
    private GiaoDichRepository giaoDichRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private NhanVienRepository nhanVienRepository;

    private GiaoDichService giaoDichService;

    @BeforeEach
    void setUp() {
        giaoDichService = new GiaoDichService(giaoDichRepository, new GiaoDichMapper(), taiKhoanRepository,
                khachHangRepository, nhanVienRepository, mock(ApplicationEventPublisher.class));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new JwtPrincipal(TAI_KHOAN_ID, "nv", List.of("ROLE_NHAN_VIEN")),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_NHAN_VIEN"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldUseTenRowsUnsortedAndNoFilterWhenNothingIsGiven() {
        dangNhapNhanVien(false);
        when(giaoDichRepository.searchList(isNull(), isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(Page.empty());

        giaoDichService.searchGiaoDich(timKiem("   ", null, null));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(giaoDichRepository).searchList(isNull(), isNull(), isNull(), isNull(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageable.getValue().getSort().isUnsorted()).isTrue();
    }

    @Test
    void shouldPassEscapedLowerCasePatternAndRequestedPage() {
        dangNhapNhanVien(false);
        when(giaoDichRepository.searchList(any(), any(), any(), any(), any(Pageable.class))).thenReturn(Page.empty());

        giaoDichService.searchGiaoDich(timKiem(" GD5_0 ", 2, 50));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(giaoDichRepository).searchList(eq("%gd5!_0%"), isNull(), isNull(), isNull(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void shouldPassStatusNameAndDateRange() {
        dangNhapNhanVien(false);
        when(giaoDichRepository.searchList(any(), any(), any(), any(), any(Pageable.class))).thenReturn(Page.empty());
        LocalDate tuNgay = LocalDate.of(2026, 9, 1);
        LocalDate denNgay = LocalDate.of(2026, 9, 1);

        giaoDichService.searchGiaoDich(new GiaoDichSearchRequest(
                null, TinhTrangGiaoDich.THANH_CONG, tuNgay, denNgay, null, null));

        verify(giaoDichRepository).searchList(isNull(), eq("THANH_CONG"), eq(tuNgay), eq(denNgay),
                any(Pageable.class));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        dangNhapNhanVien(false);

        assertThatThrownBy(() -> giaoDichService.searchGiaoDich(new GiaoDichSearchRequest(
                null, null, LocalDate.of(2026, 9, 2), LocalDate.of(2026, 9, 1), null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage(GiaoDichService.MSG_KHOANG_NGAY)
                .satisfies(e -> assertThat(((BusinessException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(giaoDichRepository, never()).searchList(any(), any(), any(), any(), any(Pageable.class));
    }

    @Test
    void shouldMapStaffBuyerSellerPropertyAndDescription() {
        dangNhapNhanVien(false);
        when(giaoDichRepository.searchList(any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row(NHAN_VIEN_ID, 206L, "DANG_XU_LY")), PageRequest.of(0, 10), 1));

        PageResponse<GiaoDichListItemResponse> result =
                giaoDichService.searchGiaoDich(timKiem(null, null, null));

        GiaoDichListItemResponse item = result.content().get(0);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(item.maGd()).isEqualTo("GD505");
        assertThat(item.moTa()).isEqualTo("Bán nhà phố Hải Châu");
        assertThat(item.nhanVien().maNv()).isEqualTo("MNV-102");
        assertThat(item.nhanVien().hoTen()).isEqualTo("Trần Thu Hà");
        assertThat(item.benMua().maKh()).isEqualTo("KH206");
        assertThat(item.benBan().maKh()).isEqualTo("KH203");
        assertThat(item.batDongSan().maBds()).isEqualTo("BDS303");
        assertThat(item.soTien()).isEqualByComparingTo("1800000000");
        assertThat(item.tyLeHoaHong()).isEqualByComparingTo("1.5");
        assertThat(item.ngayGd()).isEqualTo(LocalDate.of(2026, 9, 3));
        assertThat(item.tinhTrang()).isEqualTo(TinhTrangGiaoDich.DANG_XU_LY);
    }

    @Test
    void shouldFlagOwnTransactionInProgressForStaffAndEverythingButSuccessForAdmin() {
        when(giaoDichRepository.searchList(any(), any(), any(), any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                row(NHAN_VIEN_ID, 206L, "DANG_XU_LY"),
                row(999L, 206L, "DANG_XU_LY"),
                row(999L, 206L, "THANH_CONG"))));

        dangNhapNhanVien(false);
        assertThat(giaoDichService.searchGiaoDich(timKiem(null, null, null)).content())
                .extracting(GiaoDichListItemResponse::coTheXoa)
                .containsExactly(true, false, false);

        dangNhapNhanVien(true);
        assertThat(giaoDichService.searchGiaoDich(timKiem(null, null, null)).content())
                .extracting(GiaoDichListItemResponse::coTheXoa)
                .containsExactly(true, true, false);
    }

    @Test
    void shouldRejectWhenAccountIsMissingLockedOrNotStaff() {
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID)).thenReturn(Optional.empty());
        assertForbidden();

        TaiKhoan biKhoa = taiKhoan(nhanVien(false));
        biKhoa.setBiKhoa(true);
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID)).thenReturn(Optional.of(biKhoa));
        assertForbidden();

        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID)).thenReturn(Optional.of(new TaiKhoan()));
        assertForbidden();

        verify(giaoDichRepository, never()).searchList(any(), any(), any(), any(), any(Pageable.class));
    }

    private void assertForbidden() {
        assertThatThrownBy(() -> giaoDichService.searchGiaoDich(timKiem(null, null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)
                .satisfies(e -> assertThat(((BusinessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private static GiaoDichSearchRequest timKiem(String tuKhoa, Integer page, Integer size) {
        return new GiaoDichSearchRequest(tuKhoa, null, null, null, page, size);
    }

    private void dangNhapNhanVien(boolean laAdmin) {
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoan(nhanVien(laAdmin))));
    }

    private static NhanVien nhanVien(boolean laAdmin) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(NHAN_VIEN_ID);
        nhanVien.setLaAdmin(laAdmin);
        return nhanVien;
    }

    private static TaiKhoan taiKhoan(NhanVien nhanVien) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(TAI_KHOAN_ID);
        taiKhoan.setNhanVien(nhanVien);
        return taiKhoan;
    }

    private static GiaoDichListRow row(Long nhanVienId, Long benMuaId, String tinhTrang) {
        return new Row(505L, "GD505", "Bán nhà phố Hải Châu",
                nhanVienId, "MNV-102", "Trần Thu Hà",
                benMuaId, "KH206", "Vũ Văn Phúc",
                203L, "KH203", "Lê Minh Châu",
                303L, "BDS303",
                new BigDecimal("1800000000"), LocalDate.of(2026, 9, 3), new BigDecimal("1.50"), tinhTrang);
    }

    private record Row(
            Long getId, String getMaGd, String getMoTa,
            Long getNhanVienId, String getMaNv, String getTenNhanVien,
            Long getBenMuaId, String getMaKhMua, String getTenBenMua,
            Long getBenBanId, String getMaKhBan, String getTenBenBan,
            Long getBatDongSanId, String getMaBds,
            BigDecimal getSoTien, LocalDate getNgayGd, BigDecimal getTyLeHoaHong, String getTinhTrang)
            implements GiaoDichListRow {
    }
}
