package com.codegym.bds_backend.giaodich;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class GiaoDichServiceTest {

    @Mock
    private GiaoDichRepository giaoDichRepository;

    private GiaoDichService giaoDichService;

    @BeforeEach
    void setUp() {
        giaoDichService = new GiaoDichService(giaoDichRepository, new GiaoDichMapper());
    }

    @Test
    void shouldUseTwentyRowsNewestFirstWhenPageSizeIsNotGiven() {
        when(giaoDichRepository.findAll(ArgumentMatchers.<Specification<GiaoDich>>any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        giaoDichService.searchGiaoDich(new GiaoDichSearchRequest(null, null, null));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(giaoDichRepository).findAll(ArgumentMatchers.<Specification<GiaoDich>>any(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(GiaoDichService.SAP_XEP_MAC_DINH);
    }

    @Test
    void shouldUseRequestedPageAndSize() {
        when(giaoDichRepository.findAll(ArgumentMatchers.<Specification<GiaoDich>>any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        giaoDichService.searchGiaoDich(new GiaoDichSearchRequest("GD5", 2, 50));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(giaoDichRepository).findAll(ArgumentMatchers.<Specification<GiaoDich>>any(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void shouldMapStaffBuyerSellerAndPropertyWhenSearching() {
        when(giaoDichRepository.findAll(ArgumentMatchers.<Specification<GiaoDich>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(giaoDich()), PageRequest.of(0, 20), 1));

        PageResponse<GiaoDichListItemResponse> result =
                giaoDichService.searchGiaoDich(new GiaoDichSearchRequest(null, null, null));

        GiaoDichListItemResponse item = result.content().get(0);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(item.maGd()).isEqualTo("GD505");
        assertThat(item.nhanVien().maNv()).isEqualTo("MNV-102");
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
    void shouldEscapeLikeWildcardsInKeyword() {
        assertThat(GiaoDichSpecifications.escapeLike("50%_!")).isEqualTo("50!%!_!!");
    }

    private static GiaoDich giaoDich() {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(102L);
        nhanVien.setMaNv("MNV-102");
        nhanVien.setHoTen("Trần Thu Hà");

        BatDongSan batDongSan = new BatDongSan();
        batDongSan.setId(303L);
        batDongSan.setMaBds("BDS303");

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setId(505L);
        giaoDich.setMaGd("GD505");
        giaoDich.setNhanVien(nhanVien);
        giaoDich.setKhMua(khachHang(206L, "KH206", "Vũ Văn Phúc"));
        giaoDich.setKhBan(khachHang(203L, "KH203", "Lê Minh Châu"));
        giaoDich.setBatDongSan(batDongSan);
        giaoDich.setSoTien(new BigDecimal("1800000000"));
        giaoDich.setNgayGd(LocalDate.of(2026, 9, 3));
        giaoDich.setTyLeHoaHong(new BigDecimal("1.50"));
        giaoDich.setTinhTrang(TinhTrangGiaoDich.DANG_XU_LY);
        return giaoDich;
    }

    private static KhachHang khachHang(Long id, String maKh, String hoTen) {
        KhachHang khachHang = new KhachHang();
        khachHang.setId(id);
        khachHang.setMaKh(maKh);
        khachHang.setHoTen(hoTen);
        return khachHang;
    }
}
