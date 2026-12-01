package com.codegym.bds_backend.nhucau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.nhucau.dto.NhuCauFilter;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class NhuCauSpecificationIntegrationTest {
    @Autowired
    private NhuCauRepository nhuCauRepository;

    @Test
    void shouldNotReturnMoiBanGhiWhenQLaKyTuDaiDien() {
        long tongSo = nhuCauRepository.count();

        List<NhuCau> theoPhanTram = nhuCauRepository.findAll(NhuCauSpecification.timNhuCau(locTheoQ("%")));
        List<NhuCau> theoGachDuoi = nhuCauRepository.findAll(NhuCauSpecification.timNhuCau(locTheoQ("_")));

        assertTrue(tongSo > 0);
        assertEquals(danhSachChuaMa("%"), ids(theoPhanTram));
        assertEquals(danhSachChuaMa("_"), ids(theoGachDuoi));
        assertTrue(theoPhanTram.size() < tongSo);
    }

    @Test
    void shouldFindNhuCauTheoMaKhongPhanBietHoaThuong() {
        List<NhuCau> ketQua = nhuCauRepository.findAll(NhuCauSpecification.timNhuCau(locTheoQ("nc150")));

        assertFalse(ketQua.isEmpty());
        assertEquals(danhSachChuaMa("NC150"), ids(ketQua));
    }

    @Test
    void shouldEscapeKyTuDacBietTrongQ() {
        assertEquals("A\\\\B\\%C\\_D", NhuCauSpecification.escapeLike("A\\B%C_D"));
    }

    private static NhuCauFilter locTheoQ(String q) {
        return new NhuCauFilter(null, null, null, null, q);
    }

    private List<Long> danhSachChuaMa(String chuoi) {
        String canTim = chuoi.toUpperCase(Locale.ROOT);
        return nhuCauRepository.findAll().stream()
                .filter(nhuCau -> chua(nhuCau.getMaNc(), canTim) || chua(nhuCau.getKhachHang().getMaKh(), canTim))
                .map(NhuCau::getId)
                .sorted()
                .toList();
    }

    private static List<Long> ids(List<NhuCau> danhSach) {
        return danhSach.stream().map(NhuCau::getId).sorted().toList();
    }

    private static boolean chua(String ma, String canTim) {
        return ma != null && ma.toUpperCase(Locale.ROOT).contains(canTim);
    }
}
