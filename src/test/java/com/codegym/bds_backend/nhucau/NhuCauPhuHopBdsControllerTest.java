package com.codegym.bds_backend.nhucau;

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
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.goiy.LyDoPhuHop;
import com.codegym.bds_backend.goiy.TieuChiGoiY;
import com.codegym.bds_backend.nhucau.dto.BatDongSanNhuCauSummaryResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsItemResponse;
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
    void shouldReturnScoredMatchingDemandsWhenAdminRequests() throws Exception {
        BatDongSanNhuCauSummaryResponse bds = new BatDongSanNhuCauSummaryResponse(
                306L,
                "BDS306",
                201L,
                "KH201",
                "Nguyễn Văn An",
                LoaiBds.NHA_O,
                "Số 31 đường Tố Hữu, quận Hà Đông, Hà Nội",
                ViTri.NGOAI_O,
                Huong.TAY_BAC,
                new BigDecimal("90.00"),
                new BigDecimal("2700000000"),
                TinhTrangBds.CO_SAN);
        NhuCauResponse nhuCau = new NhuCauResponse(
                1503L,
                "NC1503",
                209L,
                "KH209",
                "Ngô Thị Lan",
                LoaiBds.NHA_O,
                ViTri.NGOAI_O,
                new BigDecimal("80"),
                new BigDecimal("120"),
                3_500_000_000L,
                4_500_000_000L,
                null,
                TrangThaiNhuCau.DA_DUYET,
                null);
        List<LyDoPhuHop> lyDo = List.of(
                new LyDoPhuHop(TieuChiGoiY.GIA, 36, 40, "Giá thấp hơn ngân sách 23%"),
                new LyDoPhuHop(TieuChiGoiY.DIEN_TICH, 35, 35, "Diện tích nằm trong khoảng"),
                new LyDoPhuHop(TieuChiGoiY.VI_TRI, 25, 25, "Cùng vị trí"));
        NhuCauPhuHopBdsPageResponse response = new NhuCauPhuHopBdsPageResponse(
                bds,
                new PageResponse<>(List.of(new NhuCauPhuHopBdsItemResponse(nhuCau, 96, lyDo)), 0, 10, 1L, 1));

        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(1L, 306L, 0, 10, null))
                .thenReturn(response);

        mockMvc.perform(get(URL, 306L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("BDS306")))
                .andExpect(jsonPath("$.data.batDongSan.maKh", is("KH201")))
                .andExpect(jsonPath("$.data.danhSachNhuCau.totalElements", is(1)))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].nhuCau.maNc", is("NC1503")))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].nhuCau.tenKhachHang", is("Ngô Thị Lan")))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].diemPhuHop", is(96)))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].lyDo[0].tieuChi", is("GIA")))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].lyDo[0].diem", is(36)))
                .andExpect(jsonPath("$.data.danhSachNhuCau.content[0].lyDo[0].diemToiDa", is(40)));
    }

    @Test
    void shouldAllowNhanVienToQueryMatchingDemands() throws Exception {
        BatDongSanNhuCauSummaryResponse bds = new BatDongSanNhuCauSummaryResponse(
                306L, "BDS306", 201L, "KH201", "Nguyễn Văn An", LoaiBds.NHA_O,
                "Hà Nội", ViTri.NGOAI_O, Huong.TAY_BAC, new BigDecimal("90.00"),
                new BigDecimal("2700000000"), TinhTrangBds.CO_SAN);
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(1L, 306L, 0, 10, null))
                .thenReturn(new NhuCauPhuHopBdsPageResponse(bds, new PageResponse<>(List.of(), 0, 10, 0L, 0)));

        mockMvc.perform(get(URL, 306L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.danhSachNhuCau.totalElements", is(0)));
    }

    @Test
    void shouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get(URL, 306L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauPhuHopBdsService, never()).findNhuCauPhuHop(any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRequests() throws Exception {
        mockMvc.perform(get(URL, 306L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauPhuHopBdsService, never()).findNhuCauPhuHop(any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void shouldReturnConflictWhenPropertyAlreadySold() throws Exception {
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(1L, 301L, 0, 10, null))
                .thenThrow(new BusinessException("Bất động sản đã bán"));

        mockMvc.perform(get(URL, 301L).with(user("ROLE_ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Bất động sản đã bán")));
    }

    @Test
    void shouldReturnNotFoundWhenPropertyMissing() throws Exception {
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(1L, 999L, 0, 10, null))
                .thenThrow(new NotFoundException("Không tìm thấy bất động sản"));

        mockMvc.perform(get(URL, 999L).with(user("ROLE_ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không tìm thấy bất động sản")));
    }

    @Test
    void shouldReturnBadRequestWhenPaginationOrSortInvalid() throws Exception {
        when(nhuCauPhuHopBdsService.findNhuCauPhuHop(1L, 306L, -1, 10, null))
                .thenThrow(BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0"));

        mockMvc.perform(get(URL, 306L).param("page", "-1").with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("page")));
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
