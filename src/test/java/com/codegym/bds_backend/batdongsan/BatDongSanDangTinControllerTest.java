package com.codegym.bds_backend.batdongsan;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.JwtService;
import com.codegym.bds_backend.auth.TaiKhoanHopLeChecker;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.auth.TokenBlacklistService;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanResponse;
import com.codegym.bds_backend.batdongsan.dto.HinhAnhBdsDto;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.GlobalExceptionHandler;
import com.codegym.bds_backend.config.AppConfig;
import com.codegym.bds_backend.config.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = BatDongSanDangTinController.class)
@Import({SecurityConfig.class, AppConfig.class, GlobalExceptionHandler.class, TaiKhoanHopLeChecker.class})
class BatDongSanDangTinControllerTest {

    private static final String URL = "/api/v1/bat-dong-san";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BatDongSanDangTinService batDongSanDangTinService;

    @MockitoBean
    private BatDongSanUploadService batDongSanUploadService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private TaiKhoanRepository taiKhoanRepository;

    @Test
    void shouldCreateBatDongSanWithCoordinates() throws Exception {
        BatDongSanResponse response = new BatDongSanResponse(
                100L,
                "BDS100",
                10L,
                "Nguyễn Văn An",
                LoaiBds.NHA_O,
                "Số 17 Nguyễn Văn Linh, Hải Châu, Đà Nẵng",
                ViTri.TRUNG_TAM,
                Huong.DONG_NAM,
                new BigDecimal("75.00"),
                new BigDecimal("3900000000"),
                new BigDecimal("52000000"),
                "Sổ hồng riêng",
                TinhTrangBds.CO_SAN,
                LocalDate.of(2026, 12, 3),
                null,
                List.of(new HinhAnhBdsDto("https://res.cloudinary.com/demo/image/upload/sample.jpg", 1)),
                new BigDecimal("16.0604200"),
                new BigDecimal("108.2156800"));
        when(batDongSanDangTinService.createBatDongSan(any(), any())).thenReturn(response);

        String body = """
                {
                  "loaiBds": "NHA_O",
                  "diaChi": "Số 17 Nguyễn Văn Linh, Hải Châu, Đà Nẵng",
                  "viTri": "TRUNG_TAM",
                  "huong": "DONG_NAM",
                  "dienTich": 75,
                  "gia": 3900000000,
                  "phapLy": "Sổ hồng riêng",
                  "danhSachHinhAnh": [
                    { "duongDan": "https://res.cloudinary.com/demo/image/upload/sample.jpg", "thuTu": 1 }
                  ],
                  "viDo": 16.0604200,
                  "kinhDo": 108.2156800
                }
                """;

        mockMvc.perform(post(URL)
                        .with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.viDo", is(16.06042)))
                .andExpect(jsonPath("$.data.kinhDo", is(108.21568)));
    }

    @Test
    void shouldReturnBadRequestWhenCoordinatesOutOfRange() throws Exception {
        String body = """
                {
                  "loaiBds": "NHA_O",
                  "diaChi": "Số 17 Nguyễn Văn Linh",
                  "viTri": "TRUNG_TAM",
                  "huong": "DONG",
                  "dienTich": 75,
                  "gia": 3900000000,
                  "danhSachHinhAnh": [
                    { "duongDan": "https://res.cloudinary.com/demo/image/upload/sample.jpg", "thuTu": 1 }
                  ],
                  "viDo": 95.5,
                  "kinhDo": -185.0
                }
                """;

        mockMvc.perform(post(URL)
                        .with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors").isArray());

        verify(batDongSanDangTinService, never()).createBatDongSan(any(), any());
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "kh1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
