package com.codegym.bds_backend.batdongsan;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangPageResponse;
import com.codegym.bds_backend.batdongsan.dto.KhachHangBdsSummaryResponse;
import com.codegym.bds_backend.batdongsan.dto.ThongKeBdsKhachHangResponse;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class BatDongSanKhachHangControllerTest {
    private static final String URL = "/api/v1/khach-hang/{id}/bat-dong-san";

    @MockitoBean
    private BatDongSanKhachHangService batDongSanKhachHangService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldReturnBatDongSanCuaKhachHangWhenAdminRequests() throws Exception {
        BatDongSanKhachHangItemResponse item = new BatDongSanKhachHangItemResponse(
                45L,
                "BDS045",
                12L,
                "KH012",
                "Nguyễn Văn Minh",
                LoaiBds.NHA_O,
                "24 Nguyễn Hữu Thọ, Hải Châu, Đà Nẵng",
                ViTri.TRUNG_TAM,
                Huong.DONG_NAM,
                new BigDecimal("85.00"),
                new BigDecimal("3200000000"),
                new BigDecimal("37647059"),
                "Sổ hồng riêng",
                TinhTrangBds.CO_SAN,
                "Gần trường học",
                LocalDate.of(2026, 11, 15));
        BatDongSanKhachHangPageResponse response = new BatDongSanKhachHangPageResponse(
                new KhachHangBdsSummaryResponse(12L, "KH012", "Nguyễn Văn Minh"),
                new ThongKeBdsKhachHangResponse(5L, 3L, 2L),
                new PageResponse<>(List.of(item), 0, 10, 1L, 1));
        when(batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                1L, 12L, TinhTrangBds.CO_SAN, "BDS045", 0, 10, null))
                .thenReturn(response);

        mockMvc.perform(get(URL, 12L)
                        .param("tinhTrang", "CO_SAN")
                        .param("tuKhoa", "BDS045")
                        .with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.khachHang.maKh", is("KH012")))
                .andExpect(jsonPath("$.data.khachHang.hoTen", is("Nguyễn Văn Minh")))
                .andExpect(jsonPath("$.data.khachHang.soDienThoai").doesNotExist())
                .andExpect(jsonPath("$.data.thongKe.tatCa", is(5)))
                .andExpect(jsonPath("$.data.thongKe.coSan", is(3)))
                .andExpect(jsonPath("$.data.thongKe.daBan", is(2)))
                .andExpect(jsonPath("$.data.danhSachBatDongSan.content[0].maBds", is("BDS045")))
                .andExpect(jsonPath("$.data.danhSachBatDongSan.content[0].tinhTrang", is("CO_SAN")));
    }

    @Test
    void shouldAllowNhanVienToSearchWithTuKhoa() throws Exception {
        BatDongSanKhachHangPageResponse response = new BatDongSanKhachHangPageResponse(
                new KhachHangBdsSummaryResponse(12L, "KH012", "Nguyễn Văn Minh"),
                new ThongKeBdsKhachHangResponse(5L, 3L, 2L),
                new PageResponse<>(List.of(), 0, 10, 0L, 0));
        when(batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                1L, 12L, null, "Hải Châu", 0, 10, null))
                .thenReturn(response);

        mockMvc.perform(get(URL, 12L)
                        .param("tuKhoa", "Hải Châu")
                        .with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.khachHang.soDienThoai").doesNotExist());
    }

    @Test
    void shouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get(URL, 12L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));

        verify(batDongSanKhachHangService, never())
                .findBatDongSanCuaKhachHang(
                        any(), any(), any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRequests() throws Exception {
        mockMvc.perform(get(URL, 12L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(batDongSanKhachHangService, never())
                .findBatDongSanCuaKhachHang(
                        any(), any(), any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void shouldReturnUnauthorizedWhenServiceRejectsInactiveAccount() throws Exception {
        when(batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                1L, 12L, null, null, 0, 10, null))
                .thenThrow(new BusinessException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại hoặc không còn hiệu lực"));

        mockMvc.perform(get(URL, 12L).with(user("ROLE_ADMIN")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    void shouldReturnNotFoundWhenCustomerMissing() throws Exception {
        when(batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                1L, 999L, null, null, 0, 10, null))
                .thenThrow(new NotFoundException("Không tìm thấy khách hàng"));

        mockMvc.perform(get(URL, 999L).with(user("ROLE_ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không tìm thấy khách hàng")));
    }

    @Test
    void shouldReturnBadRequestWhenTinhTrangIsInvalid() throws Exception {
        mockMvc.perform(get(URL, 12L)
                        .param("tinhTrang", "INVALID")
                        .with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("tinhTrang")));
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
