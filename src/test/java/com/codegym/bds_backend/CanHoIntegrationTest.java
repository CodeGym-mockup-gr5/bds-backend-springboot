package com.codegym.bds_backend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.BatDongSanDangTinService;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanResponse;
import com.codegym.bds_backend.batdongsan.dto.HinhAnhBdsDto;
import com.codegym.bds_backend.batdongsan.dto.ThemBatDongSanRequest;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.nhucau.NhuCauKhachHangService;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauRequest;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CanHoIntegrationTest {
    private static final Long TAI_KHOAN_KH_BAN_201 = 201L;
    private static final Long TAI_KHOAN_KH_MUA_203 = 203L;

    @Autowired
    private BatDongSanDangTinService batDongSanDangTinService;

    @Autowired
    private NhuCauKhachHangService nhuCauKhachHangService;

    @Autowired
    private BatDongSanRepository batDongSanRepository;

    @Autowired
    private NhuCauRepository nhuCauRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldLuuBatDongSanCanHoWhenKhachBanDangTin() {
        JwtPrincipal principal = new JwtPrincipal(TAI_KHOAN_KH_BAN_201, "kh201", List.of("ROLE_KHACH_HANG"));
        ThemBatDongSanRequest request = new ThemBatDongSanRequest(null, LoaiBds.CAN_HO,
                "Căn hộ 2003 chung cư kiểm thử, quận Cầu Giấy, Hà Nội", ViTri.TRUNG_TAM, Huong.NAM,
                new BigDecimal("70"), new BigDecimal("3500000000"), "Sổ hồng riêng", null,
                List.of(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1)),
                null, null, null);

        BatDongSanResponse response = batDongSanDangTinService.createBatDongSan(principal, request);
        entityManager.flush();
        entityManager.clear();

        assertEquals(LoaiBds.CAN_HO, response.loaiBds());
        assertEquals(LoaiBds.CAN_HO, batDongSanRepository.findById(response.id()).orElseThrow().getLoaiBds());
    }

    @Test
    void shouldLuuNhuCauCanHoWhenKhachMuaTaoNhuCau() {
        NhuCauRequest request = new NhuCauRequest(LoaiBds.CAN_HO, ViTri.NGOAI_O, new BigDecimal("55"),
                new BigDecimal("75"), 2_500_000_000L, 3_200_000_000L, "Căn hộ 2 phòng ngủ");
        Long khachHangId = ((Number) entityManager
                .createNativeQuery("SELECT khach_hang_id FROM tai_khoan WHERE id = :id")
                .setParameter("id", TAI_KHOAN_KH_MUA_203)
                .getSingleResult()).longValue();
        nhuCauRepository.softDeleteByKhachHangId(khachHangId, LocalDateTime.now());

        NhuCauKhachHangResponse response = nhuCauKhachHangService.createNhuCauCuaToi(TAI_KHOAN_KH_MUA_203, request);
        entityManager.flush();
        entityManager.clear();

        assertEquals(LoaiBds.CAN_HO, response.loaiBds());
        assertEquals(LoaiBds.CAN_HO, nhuCauRepository.findById(response.id()).orElseThrow().getLoaiBds());
    }
}
