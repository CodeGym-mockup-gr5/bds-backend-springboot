package com.codegym.bds_backend.thongke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKePageResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ThongKeServiceTest {
    @Mock
    private ThongKeRepository thongKeRepository;

    @InjectMocks
    private ThongKeService thongKeService;

    @Test
    void shouldReturnFullYearThongKeWith12MonthsAndTotalsWhenThangIsNull() {
        LocalDate tuNgay = LocalDate.of(2026, 1, 1);
        LocalDate denNgay = LocalDate.of(2027, 1, 1);

        when(thongKeRepository.findDanhSachNamGiaoDich(TinhTrangGiaoDich.THANH_CONG))
                .thenReturn(List.of(2026, 2025));
        when(thongKeRepository.sumTongHopTrongKy(TinhTrangGiaoDich.THANH_CONG, tuNgay, denNgay))
                .thenReturn(new ThongKeKyProjection(
                        2L, new BigDecimal("6000000000"), new BigDecimal("90000000")));
        when(thongKeRepository.countTheoThangTrongNam(TinhTrangGiaoDich.THANH_CONG, tuNgay, denNgay))
                .thenReturn(List.of(
                        new ThongKeThangProjection(6, 2L),
                        new ThongKeThangProjection(11, 5L)));
        when(thongKeRepository.findChiTietGiaoDich(
                eq(TinhTrangGiaoDich.THANH_CONG), eq(tuNgay), eq(denNgay), any(Pageable.class)))
                .thenReturn(new PageImpl<>(
                        List.of(
                                new GiaoDichThongKeProjection(
                                        502L,
                                        "GD502",
                                        LocalDate.of(2026, 6, 25),
                                        302L,
                                        ViTri.NGOAI_O,
                                        "Số 8 đường Phạm Văn Đồng, TP. Thủ Đức, TP. Hồ Chí Minh",
                                        new BigDecimal("3600000000"),
                                        new BigDecimal("1.50"),
                                        new BigDecimal("54000000")),
                                new GiaoDichThongKeProjection(
                                        501L,
                                        "GD501",
                                        LocalDate.of(2026, 6, 12),
                                        301L,
                                        ViTri.TRUNG_TAM,
                                        "Lô 12 đường Nguyễn Chí Thanh, quận Đống Đa, Hà Nội",
                                        new BigDecimal("2400000000"),
                                        new BigDecimal("1.50"),
                                        new BigDecimal("36000000"))),
                        PageRequest.of(0, 10),
                        2));

        ThongKeResponse result = thongKeService.getThongKe(2026, null, 0, 10);

        assertEquals(2026, result.nam());
        assertNull(result.thang());
        assertEquals("VND", result.donViTien());
        assertEquals(List.of(2026, 2025), result.danhSachNam());
        assertEquals(2L, result.soGiaoDichThanhCong());
        assertEquals(new BigDecimal("90000000"), result.tongThuNhap());

        assertEquals(12, result.bieuDoTheoThang().size());
        assertEquals(0L, result.bieuDoTheoThang().get(0).soGiaoDichThanhCong());
        assertEquals(2L, result.bieuDoTheoThang().get(5).soGiaoDichThanhCong());
        assertEquals(5L, result.bieuDoTheoThang().get(10).soGiaoDichThanhCong());
        assertEquals(0L, result.bieuDoTheoThang().get(11).soGiaoDichThanhCong());

        assertEquals(2, result.chiTietGiaoDich().content().size());
        assertEquals("Ngoại ô · Thủ Đức", result.chiTietGiaoDich().content().get(0).viTriBds());
        assertEquals("Trung tâm · Đống Đa", result.chiTietGiaoDich().content().get(1).viTriBds());
        assertEquals(new BigDecimal("6000000000"), result.tongGiaCaTrang());
        assertEquals(new BigDecimal("90000000"), result.tongLoiNhuanTrang());
        assertEquals(new BigDecimal("6000000000"), result.tongGiaCaKy());
        assertEquals(new BigDecimal("90000000"), result.tongLoiNhuanKy());
    }

    @Test
    void shouldFilterKpiAndTableByMonthWhileKeepingFullYearChartWhenThangIsProvided() {
        LocalDate dauThang = LocalDate.of(2026, 8, 1);
        LocalDate sauThang = LocalDate.of(2026, 9, 1);
        LocalDate dauNam = LocalDate.of(2026, 1, 1);
        LocalDate sauNam = LocalDate.of(2027, 1, 1);

        when(thongKeRepository.findDanhSachNamGiaoDich(TinhTrangGiaoDich.THANH_CONG))
                .thenReturn(List.of(2026));
        when(thongKeRepository.sumTongHopTrongKy(TinhTrangGiaoDich.THANH_CONG, dauThang, sauThang))
                .thenReturn(new ThongKeKyProjection(
                        1L, new BigDecimal("3300000000"), new BigDecimal("66000000")));
        when(thongKeRepository.countTheoThangTrongNam(TinhTrangGiaoDich.THANH_CONG, dauNam, sauNam))
                .thenReturn(List.of(
                        new ThongKeThangProjection(6, 2L),
                        new ThongKeThangProjection(8, 1L)));
        when(thongKeRepository.findChiTietGiaoDich(
                eq(TinhTrangGiaoDich.THANH_CONG), eq(dauThang), eq(sauThang), any(Pageable.class)))
                .thenReturn(new PageImpl<>(
                        List.of(new GiaoDichThongKeProjection(
                                504L,
                                null,
                                LocalDate.of(2026, 8, 19),
                                310L,
                                ViTri.NGOAI_O,
                                "Số 14 đường Nguyễn Duy Trinh, TP. Thủ Đức, TP. Hồ Chí Minh",
                                new BigDecimal("3300000000"),
                                new BigDecimal("2.00"),
                                null)),
                        PageRequest.of(0, 10),
                        1));

        ThongKeResponse result = thongKeService.getThongKe(2026, 8, 0, 10);

        assertEquals(2026, result.nam());
        assertEquals(8, result.thang());
        assertEquals(1L, result.soGiaoDichThanhCong());
        assertEquals(new BigDecimal("66000000"), result.tongThuNhap());
        assertEquals(2L, result.bieuDoTheoThang().get(5).soGiaoDichThanhCong());
        assertEquals(1L, result.bieuDoTheoThang().get(7).soGiaoDichThanhCong());
        assertEquals("GD504", result.chiTietGiaoDich().content().get(0).maGiaoDich());
        assertEquals(new BigDecimal("66000000"), result.chiTietGiaoDich().content().get(0).loiNhuan());
        verify(thongKeRepository).countTheoThangTrongNam(TinhTrangGiaoDich.THANH_CONG, dauNam, sauNam);
    }

    @Test
    void shouldReturnZeroesAnd12EmptyMonthsWhenPeriodHasNoTransactions() {
        int namHienTai = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).getYear();
        when(thongKeRepository.findDanhSachNamGiaoDich(TinhTrangGiaoDich.THANH_CONG))
                .thenReturn(List.of());
        when(thongKeRepository.sumTongHopTrongKy(any(), any(), any()))
                .thenReturn(new ThongKeKyProjection(0L, null, null));
        when(thongKeRepository.countTheoThangTrongNam(any(), any(), any()))
                .thenReturn(List.of());
        when(thongKeRepository.findChiTietGiaoDich(any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        ThongKeResponse result = thongKeService.getThongKe(null, 12, 0, 10);

        assertEquals(namHienTai, result.nam());
        assertEquals(12, result.thang());
        assertEquals(List.of(namHienTai), result.danhSachNam());
        assertEquals(0L, result.soGiaoDichThanhCong());
        assertEquals(BigDecimal.ZERO, result.tongThuNhap());
        assertEquals(12, result.bieuDoTheoThang().size());
        assertTrue(result.bieuDoTheoThang().stream().allMatch(item -> item.soGiaoDichThanhCong() == 0L));
        assertTrue(result.chiTietGiaoDich().content().isEmpty());
        assertEquals(BigDecimal.ZERO, result.tongGiaCaTrang());
        assertEquals(BigDecimal.ZERO, result.tongLoiNhuanTrang());
    }

    @Test
    void shouldDistinguishPageTotalsFromPeriodTotalsInChiTietGiaoDich() {
        LocalDate dauNam = LocalDate.of(2026, 1, 1);
        LocalDate sauNam = LocalDate.of(2027, 1, 1);

        when(thongKeRepository.sumTongHopTrongKy(TinhTrangGiaoDich.THANH_CONG, dauNam, sauNam))
                .thenReturn(new ThongKeKyProjection(
                        2L, new BigDecimal("5000000000"), new BigDecimal("100000000")));
        when(thongKeRepository.findChiTietGiaoDich(
                eq(TinhTrangGiaoDich.THANH_CONG), eq(dauNam), eq(sauNam), any(Pageable.class)))
                .thenReturn(new PageImpl<>(
                        List.of(new GiaoDichThongKeProjection(
                                501L,
                                "GD501",
                                LocalDate.of(2026, 7, 8),
                                305L,
                                ViTri.TRUNG_TAM,
                                "Lô 3 đường Lê Hồng Phong, quận Ngô Quyền, Hải Phòng",
                                new BigDecimal("2000000000"),
                                new BigDecimal("2.00"),
                                new BigDecimal("40000000"))),
                        PageRequest.of(0, 1),
                        2));

        GiaoDichThongKePageResponse result = thongKeService.getChiTietGiaoDich(2026, null, 0, 1);

        assertEquals(new BigDecimal("2000000000"), result.tongGiaCaTrang());
        assertEquals(new BigDecimal("40000000"), result.tongLoiNhuanTrang());
        assertEquals(new BigDecimal("5000000000"), result.tongGiaCaKy());
        assertEquals(new BigDecimal("100000000"), result.tongLoiNhuanKy());
        assertEquals(2L, result.chiTietGiaoDich().totalElements());
        assertEquals(2, result.chiTietGiaoDich().totalPages());
    }

    @Test
    void shouldThrowBadRequestWhenParamsAreInvalid() {
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(1999, null, 0, 10));
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(2101, null, 0, 10));
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(2026, 0, 0, 10));
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(2026, 13, 0, 10));
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(2026, null, -1, 10));
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(2026, null, 0, 0));
        assertThrows(BadRequestException.class, () -> thongKeService.getThongKe(2026, null, 0, 101));
    }

    @Test
    void shouldFormatViTriBdsCleanlyAcrossAddressPatterns() {
        assertEquals("Trung tâm · Hải Châu", ThongKeService.formatViTriBds(
                ViTri.TRUNG_TAM, "Số 17 đường Nguyễn Văn Linh, quận Hải Châu, Đà Nẵng"));
        assertEquals("Trung tâm · Quận 1", ThongKeService.formatViTriBds(
                ViTri.TRUNG_TAM, "Số 58 đường Trần Quang Khải, quận 1, TP. Hồ Chí Minh"));
        assertEquals("Ngoại ô · Thủ Đức", ThongKeService.formatViTriBds(
                ViTri.NGOAI_O, "Số 27 đường số 9, phường Linh Trung, TP. Thủ Đức, TP. Hồ Chí Minh"));
        assertEquals("Trung tâm · Hải Châu", ThongKeService.formatViTriBds(
                ViTri.TRUNG_TAM, "53 Nguyễn Văn Linh, Hải Châu, Đà Nẵng"));
        assertEquals("Trung tâm · 150 Trần Đại Nghĩa", ThongKeService.formatViTriBds(
                ViTri.TRUNG_TAM, "150 Trần Đại Nghĩa"));
        assertEquals("Trung tâm", ThongKeService.formatViTriBds(ViTri.TRUNG_TAM, null));
        assertEquals("", ThongKeService.formatViTriBds(null, null));
    }
}
