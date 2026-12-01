package com.codegym.bds_backend.giaodich;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.CurrentUser;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class GiaoDichServiceTest {

    @Mock
    private GiaoDichRepository giaoDichRepository;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private NhanVienRepository nhanVienRepository;

    private GiaoDichService giaoDichService;

    @BeforeEach
    void setUp() {
        giaoDichService = new GiaoDichService(
                giaoDichRepository, new GiaoDichMapper(), currentUser, nhanVienRepository);
    }

    @Test
    void shouldUseTenRowsNewestFirstAndNoFilterWhenNothingIsGiven() {
        when(giaoDichRepository.searchList(isNull(), any(Pageable.class))).thenReturn(Page.empty());

        giaoDichService.searchGiaoDich(new GiaoDichSearchRequest("   ", null, null));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(giaoDichRepository).searchList(isNull(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageable.getValue().getSort()).isEqualTo(GiaoDichService.DEFAULT_SORT);
    }

    @Test
    void shouldPassEscapedLowerCasePatternAndRequestedPage() {
        when(giaoDichRepository.searchList(any(), any(Pageable.class))).thenReturn(Page.empty());

        giaoDichService.searchGiaoDich(new GiaoDichSearchRequest(" GD5_0 ", 2, 50));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(giaoDichRepository).searchList(eq("%gd5!_0%"), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void shouldMapStaffBuyerSellerPropertyAndDescription() {
        when(giaoDichRepository.searchList(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row(102L, 206L)), PageRequest.of(0, 10), 1));

        PageResponse<GiaoDichListItemResponse> result =
                giaoDichService.searchGiaoDich(new GiaoDichSearchRequest(null, null, null));

        GiaoDichListItemResponse item = result.content().get(0);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(item.maGd()).isEqualTo("GD505");
        assertThat(item.moTa()).isEqualTo("Bán nhà phố Hải Châu");
        assertThat(item.nhanVien().maNv()).isEqualTo("MNV-102");
        assertThat(item.nhanVien().hoTen()).isEqualTo("Trần Thu Hà");
        assertThat(item.benMua().maKh()).isEqualTo("KH206");
        assertThat(item.benMua().hoTen()).isEqualTo("Vũ Văn Phúc");
        assertThat(item.benBan().maKh()).isEqualTo("KH203");
        assertThat(item.batDongSan().maBds()).isEqualTo("BDS303");
        assertThat(item.soTien()).isEqualByComparingTo("1800000000");
        assertThat(item.tyLeHoaHong()).isEqualByComparingTo("1.5");
        assertThat(item.ngayGd()).isEqualTo(LocalDate.of(2026, 9, 3));
        assertThat(item.tinhTrang()).isEqualTo(TinhTrangGiaoDich.DANG_XU_LY);
    }

    @Test
    void shouldReturnNullPartyWhenItWasSoftDeleted() {
        when(giaoDichRepository.searchList(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row(null, null)), PageRequest.of(0, 10), 1));

        GiaoDichListItemResponse item = giaoDichService
                .searchGiaoDich(new GiaoDichSearchRequest(null, null, null))
                .content()
                .get(0);

        assertThat(item.maGd()).isEqualTo("GD505");
        assertThat(item.nhanVien()).isNull();
        assertThat(item.benMua()).isNull();
        assertThat(item.benBan().maKh()).isEqualTo("KH203");
    }

    @Test
    void shouldFlagRowsAdminCanDelete() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(giaoDichRepository.searchList(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row(102L, 206L)), PageRequest.of(0, 10), 1));

        GiaoDichListItemResponse item = giaoDichService
                .searchGiaoDich(new GiaoDichSearchRequest(null, null, null))
                .content()
                .get(0);

        assertThat(item.coTheXoa()).isTrue();
    }

    @Test
    void shouldNotFlagRowsWhenSignedInUserIsNotTheirStaff() {
        when(giaoDichRepository.searchList(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row(102L, 206L)), PageRequest.of(0, 10), 1));

        GiaoDichListItemResponse item = giaoDichService
                .searchGiaoDich(new GiaoDichSearchRequest(null, null, null))
                .content()
                .get(0);

        assertThat(item.coTheXoa()).isFalse();
    }

    private static GiaoDichListRow row(Long nhanVienId, Long benMuaId) {
        return new GiaoDichListRow(
                505L, "GD505", "Bán nhà phố Hải Châu",
                nhanVienId, nhanVienId == null ? null : "MNV-102", nhanVienId == null ? null : "Trần Thu Hà",
                benMuaId, benMuaId == null ? null : "KH206", benMuaId == null ? null : "Vũ Văn Phúc",
                203L, "KH203", "Lê Minh Châu",
                303L, "BDS303",
                new BigDecimal("1800000000"), LocalDate.of(2026, 9, 3), new BigDecimal("1.50"),
                TinhTrangGiaoDich.DANG_XU_LY);
    }
}
