package com.codegym.bds_backend.thongke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.thongke.dto.GiaoDichThongKeItemResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeThangItemResponse;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ThongKeRepositoryIntegrationTest {
    @Autowired
    private ThongKeService thongKeService;

    @Test
    void shouldQuerySampleData2026AccuratelyFromMysql() {
        ThongKeResponse nam2026 = thongKeService.getThongKe(2026, null, 0, 10);

        assertEquals(2026, nam2026.nam());
        assertEquals("VND", nam2026.donViTien());
        assertTrue(nam2026.danhSachNam().contains(2026));
        assertTrue(nam2026.soGiaoDichThanhCong() >= 4L);
        assertTrue(nam2026.tongThuNhap().compareTo(new BigDecimal("206000000")) >= 0);
        assertEquals(12, nam2026.bieuDoTheoThang().size());

        long tongTuBieuDo = nam2026.bieuDoTheoThang().stream()
                .mapToLong(ThongKeThangItemResponse::soGiaoDichThanhCong)
                .sum();
        assertEquals(nam2026.soGiaoDichThanhCong(), tongTuBieuDo);

        List<GiaoDichThongKeItemResponse> rows = nam2026.chiTietGiaoDich().content();
        assertFalse(rows.isEmpty());
        for (int i = 1; i < rows.size(); i++) {
            assertFalse(rows.get(i).ngayGiaoDich().isAfter(rows.get(i - 1).ngayGiaoDich()));
        }
        for (GiaoDichThongKeItemResponse item : rows) {
            assertNotNull(item.maGiaoDich());
            assertNotNull(item.viTriBds());
            assertFalse(item.viTriBds().isBlank());
            assertTrue(item.loiNhuan().compareTo(BigDecimal.ZERO) >= 0);
        }
    }

    @Test
    void shouldFilterMonth6AndMonth12In2026CorrectlyFromMysql() {
        ThongKeResponse thang6 = thongKeService.getThongKe(2026, 6, 0, 10);
        assertTrue(thang6.soGiaoDichThanhCong() >= 2L);
        assertTrue(thang6.chiTietGiaoDich().content().stream()
                .allMatch(item -> item.ngayGiaoDich().getYear() == 2026
                        && item.ngayGiaoDich().getMonthValue() == 6));

        ThongKeResponse thang12 = thongKeService.getThongKe(2026, 12, 0, 10);
        assertEquals(0L, thang12.soGiaoDichThanhCong());
        assertEquals(BigDecimal.ZERO, thang12.tongThuNhap());
        assertTrue(thang12.chiTietGiaoDich().content().isEmpty());
        assertEquals(12, thang12.bieuDoTheoThang().size());
        assertEquals(0L, thang12.bieuDoTheoThang().get(11).soGiaoDichThanhCong());
    }
}
