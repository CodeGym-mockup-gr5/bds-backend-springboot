package com.codegym.bds_backend.goiy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.goiy.dto.GoiYBatDongSanResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class GoiYBatDongSanIntegrationTest {
    private static final Long TAI_KHOAN_ADMIN = 206L;
    private static final Long TAI_KHOAN_KH203 = 203L;
    private static final Long NC1503 = 1503L;
    private static final Long KH203 = 203L;

    @Autowired
    private GoiYBatDongSanService goiYBatDongSanService;

    @Test
    void shouldGoiYBds1513ChoNc1503VaKhongGoiYBdsCuaChinhKhach() {
        List<GoiYBatDongSanResponse> ketQua = goiYBatDongSanService.findGoiYBatDongSan(TAI_KHOAN_ADMIN, NC1503);

        Optional<GoiYBatDongSanResponse> bds1513 = timTheoMa(ketQua, "BDS1513");
        assertTrue(bds1513.isPresent());
        assertTrue(bds1513.get().diemPhuHop() >= ChamDiemGoiY.DIEM_TOI_THIEU);
        assertTrue(bds1513.get().diemPhuHop() < 100);
        assertFalse(timTheoMa(ketQua, "BDS1514").isPresent());
        assertTrue(ketQua.stream().noneMatch(item -> KH203.equals(item.batDongSan().khachHangId())));
        assertTrue(ketQua.size() <= GoiYBatDongSanService.SO_GOI_Y_TOI_DA);
    }

    @Test
    void shouldTraCungKetQuaWhenKhachXemNhuCauCuaMinh() {
        List<GoiYBatDongSanResponse> theoAdmin = goiYBatDongSanService.findGoiYBatDongSan(TAI_KHOAN_ADMIN, NC1503);
        List<GoiYBatDongSanResponse> theoKhach = goiYBatDongSanService.findGoiYBatDongSan(TAI_KHOAN_KH203, NC1503);

        assertTrue(theoKhach.stream().allMatch(item -> item.batDongSan().khachHangId() == null));
        assertTrue(theoAdmin.stream().map(item -> item.batDongSan().id()).toList()
                .equals(theoKhach.stream().map(item -> item.batDongSan().id()).toList()));
    }

    private static Optional<GoiYBatDongSanResponse> timTheoMa(List<GoiYBatDongSanResponse> ketQua, String maBds) {
        return ketQua.stream().filter(item -> maBds.equals(item.batDongSan().maBds())).findFirst();
    }
}
