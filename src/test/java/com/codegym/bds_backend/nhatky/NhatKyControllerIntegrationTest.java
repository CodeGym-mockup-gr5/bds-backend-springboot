package com.codegym.bds_backend.nhatky;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class NhatKyControllerIntegrationTest {
    private static final String URL = "/api/v1/nhat-ky";

    @Autowired
    private NhatKyHoatDongRepository nhatKyHoatDongRepository;

    private MockMvc mockMvc;
    private String maKiemThu;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        maKiemThu = "itnk-" + UUID.randomUUID();
        luuNhatKy(HanhDongNhatKy.TAO_GIAO_DICH, LocalDateTime.of(2026, 12, 1, 0, 0));
        luuNhatKy(HanhDongNhatKy.TAO_GIAO_DICH, LocalDateTime.of(2026, 12, 3, 23, 59, 59));
        luuNhatKy(HanhDongNhatKy.TAO_GIAO_DICH, LocalDateTime.of(2026, 12, 4, 0, 0));
        luuNhatKy(HanhDongNhatKy.XOA_GIAO_DICH, LocalDateTime.of(2026, 12, 2, 10, 0));
    }

    @Test
    void shouldLocTheoHanhDongKhoangNgayBaoGomHaiDauVaTuKhoaSapGiamDan() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap("ROLE_ADMIN"))
                        .param("hanhDong", "TAO_GIAO_DICH")
                        .param("tuNgay", "2026-12-01")
                        .param("denNgay", "2026-12-03")
                        .param("tuKhoa", maKiemThu.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalElements", is(2)))
                .andExpect(jsonPath("$.data.content[0].thoiDiem", startsWith("2026-12-03T23:59:59")))
                .andExpect(jsonPath("$.data.content[0].hanhDong", is("TAO_GIAO_DICH")))
                .andExpect(jsonPath("$.data.content[0].tenDangNhap", is("itnk_admin")))
                .andExpect(jsonPath("$.data.content[0].doiTuongId", is("7")))
                .andExpect(jsonPath("$.data.content[1].thoiDiem", startsWith("2026-12-01T00:00")));
    }

    @Test
    void shouldTraVe400TheoDenNgayKhiTuNgaySauDenNgay() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap("ROLE_ADMIN"))
                        .param("tuNgay", "2026-12-05")
                        .param("denNgay", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("denNgay")));
    }

    @Test
    void shouldTraVe400KhiSizeVuotQua100() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap("ROLE_ADMIN")).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("size")));
    }

    @Test
    void shouldTraVe403ChoNhanVienVaKhachHang() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(URL).with(dangNhap("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden());
    }

    private void luuNhatKy(HanhDongNhatKy hanhDong, LocalDateTime thoiDiem) {
        NhatKyHoatDong nhatKy = new NhatKyHoatDong();
        nhatKy.setEventId(UUID.randomUUID().toString());
        nhatKy.setThoiDiem(thoiDiem);
        nhatKy.setTaiKhoanId(1L);
        nhatKy.setTenDangNhap("itnk_admin");
        nhatKy.setVaiTro("ADMIN");
        nhatKy.setHanhDong(hanhDong);
        nhatKy.setDoiTuong("GIAO_DICH");
        nhatKy.setDoiTuongId("7");
        nhatKy.setMoTa("maKiemThu=" + maKiemThu);
        nhatKyHoatDongRepository.save(nhatKy);
    }

    private static RequestPostProcessor dangNhap(String role) {
        JwtPrincipal principal = new JwtPrincipal(1L, "itnk", List.of(role));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(role))));
    }
}
