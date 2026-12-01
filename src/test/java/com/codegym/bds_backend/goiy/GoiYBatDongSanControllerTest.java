package com.codegym.bds_backend.goiy;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanListItemResponse;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.goiy.dto.GoiYBatDongSanResponse;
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
class GoiYBatDongSanControllerTest {
    private static final String URL_GOI_Y = "/api/v1/nhu-cau/{id}/goi-y";

    @MockitoBean
    private GoiYBatDongSanService goiYBatDongSanService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldReturnForbiddenWhenKhachXemGoiYNhuCauCuaNguoiKhac() throws Exception {
        when(goiYBatDongSanService.findGoiYBatDongSan(1L, 401L)).thenThrow(new BusinessException(
                HttpStatus.FORBIDDEN, "Bạn chỉ được xem gợi ý cho nhu cầu của chính mình"));

        mockMvc.perform(get(URL_GOI_Y, 401L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Bạn chỉ được xem gợi ý cho nhu cầu của chính mình")));
    }

    @Test
    void shouldReturnDanhSachGoiYWhenKhachXemNhuCauCuaMinh() throws Exception {
        BatDongSanListItemResponse bds = new BatDongSanListItemResponse(1513L, "BDS1513", null, null, null,
                LoaiBds.NHA_O, "Số 27 đường số 9", ViTri.NGOAI_O, Huong.BAC, new BigDecimal("85"),
                new BigDecimal("4900000000"), null, TinhTrangBds.CO_SAN, null, LocalDate.of(2026, 10, 30), null);
        List<LyDoPhuHop> lyDo = List.of(
                new LyDoPhuHop(TieuChiGoiY.GIA, 16, 40, "Giá cao hơn ngân sách 9%"),
                new LyDoPhuHop(TieuChiGoiY.DIEN_TICH, 35, 35, "Diện tích nằm trong khoảng"),
                new LyDoPhuHop(TieuChiGoiY.VI_TRI, 25, 25, "Cùng vị trí"));
        when(goiYBatDongSanService.findGoiYBatDongSan(1L, 1503L))
                .thenReturn(List.of(new GoiYBatDongSanResponse(bds, 76, lyDo)));

        mockMvc.perform(get(URL_GOI_Y, 1503L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.length()", is(1)))
                .andExpect(jsonPath("$.data[0].batDongSan.maBds", is("BDS1513")))
                .andExpect(jsonPath("$.data[0].diemPhuHop", is(76)))
                .andExpect(jsonPath("$.data[0].lyDo[0].tieuChi", is("GIA")))
                .andExpect(jsonPath("$.data[0].lyDo[0].diemToiDa", is(40)));
    }

    @Test
    void shouldReturnUnauthorizedWhenChuaDangNhap() throws Exception {
        mockMvc.perform(get(URL_GOI_Y, 1503L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));

        verifyNoInteractions(goiYBatDongSanService);
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
