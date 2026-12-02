package com.codegym.bds_backend.nhucau;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhucau.dto.BatDongSanNhuCauSummaryResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class NhuCauPhuHopBdsControllerTest {
    private static final String URL = "/api/v1/bat-dong-san/{id}/nhu-cau-phu-hop";

    @MockitoBean
    private NhuCauPhuHopBdsService nhuCauPhuHopBdsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldReturnMatchingDemandsWhenAdminRequests() throws Exception {
        BatDongSanNhuCauSummaryResponse bds = new BatDongSanNhuCauSummaryResponse(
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
                TinhTrangBds.CO_SAN);
        NhuCauResponse nhuCau = new NhuCauResponse(
                404L,
                "NC404",
                209L,
                "KH209",
                "Ngô Thị Lan",
                LoaiBds.NHA_O,
                ViTri.TRUNG_TAM,
                new BigDecimal("60"),
                new BigDecimal("90"),
                3_000_000_000L,
                3_500_000_000L,
                "Ưu tiên có sân đỗ xe",
                TrangThaiNhuCau.DA_DUYET,
                null);
        NhuCauPhuHopBdsPageResponse response = new NhuCauPhuHopBdsPageResponse(
                bds, new PageResponse<>(List.of(nhuCau), 0, 10, 1L, 1));

        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(
                eq(1L), eq(45L), any(NhuCauPhuHopBdsFilter.class), eq(0), eq(10), eq(null)))
                .thenReturn(response);

        mockMvc.perform(get(URL, 45L)
                        .param("khachHangId", "12")
                        .param("tuKhoa", "NC404")
                        .with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("BDS045")))
                .andExpect(jsonPath("$.data.batDongSan.maKh", is("KH012")))
                .andExpect(jsonPath("$.data.danhSachNhuCau.totalElements", is(1)))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].maNc", is("NC404")))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].tenKhachHang", is("Ngô Thị Lan")));
    }

    @Test
    void shouldAllowNhanVienToQueryMatchingDemands() throws Exception {
        BatDongSanNhuCauSummaryResponse bds = new BatDongSanNhuCauSummaryResponse(
                45L, "BDS045", 12L, "KH012", "Nguyễn Văn Minh", LoaiBds.NHA_O,
                "Đà Nẵng", ViTri.TRUNG_TAM, Huong.DONG_NAM, new BigDecimal("85.00"),
                new BigDecimal("3200000000"), TinhTrangBds.CO_SAN);
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(
                eq(1L), eq(45L), any(NhuCauPhuHopBdsFilter.class), eq(0), eq(10), eq(null)))
                .thenReturn(new NhuCauPhuHopBdsPageResponse(bds, new PageResponse<>(List.of(), 0, 10, 0L, 0)));

        mockMvc.perform(get(URL, 45L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.danhSachNhuCau.totalElements", is(0)));
    }

    @Test
    void shouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get(URL, 45L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauPhuHopBdsService, never()).findNhuCauPhuHop(any(), any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRequests() throws Exception {
        mockMvc.perform(get(URL, 45L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauPhuHopBdsService, never()).findNhuCauPhuHop(any(), any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void shouldReturnNotFoundWhenPropertyMissing() throws Exception {
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(
                eq(1L), eq(999L), any(NhuCauPhuHopBdsFilter.class), eq(0), eq(10), eq(null)))
                .thenThrow(new NotFoundException("Không tìm thấy bất động sản"));

        mockMvc.perform(get(URL, 999L).with(user("ROLE_ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không tìm thấy bất động sản")));
    }

    @Test
    void shouldReturnBadRequestWhenFilterOrEnumInvalid() throws Exception {
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(
                eq(1L), eq(45L), any(NhuCauPhuHopBdsFilter.class), eq(-1), eq(10), eq(null)))
                .thenThrow(BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0"));

        mockMvc.perform(get(URL, 45L).param("page", "-1").with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("page")));

        mockMvc.perform(get(URL, 45L).param("loaiBds", "INVALID").with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("loaiBds")));
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
