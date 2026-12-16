package com.codegym.bds_backend.thongke;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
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
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKeItemResponse;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKePageResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeThangItemResponse;
import com.codegym.bds_backend.thongke.dto.TongKyResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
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
class ThongKeControllerTest {
    private static final String URL_THONG_KE = "/api/v1/thong-ke";
    private static final String URL_GIAO_DICH = "/api/v1/thong-ke/giao-dich";

    @MockitoBean
    private ThongKeService thongKeService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldReturnThongKeWhenAdminRequests() throws Exception {
        GiaoDichThongKeItemResponse dong = new GiaoDichThongKeItemResponse(
                501L,
                "GD501",
                LocalDate.of(2026, 6, 12),
                301L,
                ViTri.TRUNG_TAM,
                "Lô 12 đường Nguyễn Chí Thanh, quận Đống Đa, Hà Nội",
                "Trung tâm · Đống Đa",
                new BigDecimal("2400000000"),
                new BigDecimal("1.50"),
                new BigDecimal("36000000"));
        List<ThongKeThangItemResponse> bieuDo = IntStream.rangeClosed(1, 12)
                .mapToObj(t -> new ThongKeThangItemResponse(t, t == 6 ? 1L : 0L))
                .toList();
        ThongKeResponse response = new ThongKeResponse(
                2026,
                null,
                List.of(2026),
                "VND",
                1L,
                new BigDecimal("36000000"),
                bieuDo,
                new PageResponse<>(List.of(dong), 0, 10, 1, 1),
                new BigDecimal("2400000000"),
                new BigDecimal("36000000"),
                new BigDecimal("2400000000"),
                new BigDecimal("36000000"),
                new TongKyResponse(0L, BigDecimal.ZERO),
                null,
                null);
        when(thongKeService.getThongKe(1L, 2026, null, 0, 10)).thenReturn(response);

        mockMvc.perform(get(URL_THONG_KE)
                        .param("nam", "2026")
                        .with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.nam", is(2026)))
                .andExpect(jsonPath("$.data.thang", nullValue()))
                .andExpect(jsonPath("$.data.donViTien", is("VND")))
                .andExpect(jsonPath("$.data.soGiaoDichThanhCong", is(1)))
                .andExpect(jsonPath("$.data.tongThuNhap", is(36000000)))
                .andExpect(jsonPath("$.data.bieuDoTheoThang", hasSize(12)))
                .andExpect(jsonPath("$.data.chiTietGiaoDich.content[0].maGiaoDich", is("GD501")))
                .andExpect(jsonPath("$.data.chiTietGiaoDich.content[0].viTriBds", is("Trung tâm · Đống Đa")));
    }

    @Test
    void shouldReturnChiTietGiaoDichWhenAdminRequests() throws Exception {
        GiaoDichThongKeItemResponse dong = new GiaoDichThongKeItemResponse(
                504L,
                "GD504",
                LocalDate.of(2026, 8, 19),
                310L,
                ViTri.NGOAI_O,
                "Số 14 đường Nguyễn Duy Trinh, TP. Thủ Đức, TP. Hồ Chí Minh",
                "Ngoại ô · Thủ Đức",
                new BigDecimal("3300000000"),
                new BigDecimal("2.00"),
                new BigDecimal("66000000"));
        GiaoDichThongKePageResponse response = new GiaoDichThongKePageResponse(
                "VND",
                new PageResponse<>(List.of(dong), 0, 10, 1, 1),
                new BigDecimal("3300000000"),
                new BigDecimal("66000000"),
                new BigDecimal("3300000000"),
                new BigDecimal("66000000"));
        when(thongKeService.getChiTietGiaoDich(1L, 2026, 8, 0, 10)).thenReturn(response);

        mockMvc.perform(get(URL_GIAO_DICH)
                        .param("nam", "2026")
                        .param("thang", "8")
                        .with(user("ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.donViTien", is("VND")))
                .andExpect(jsonPath("$.data.chiTietGiaoDich.content[0].maGiaoDich", is("GD504")))
                .andExpect(jsonPath("$.data.tongGiaCaTrang", is(3300000000L)))
                .andExpect(jsonPath("$.data.tongLoiNhuanTrang", is(66000000)));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienRequests() throws Exception {
        mockMvc.perform(get(URL_THONG_KE).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
        mockMvc.perform(get(URL_GIAO_DICH).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(thongKeService, never()).getThongKe(any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRequests() throws Exception {
        mockMvc.perform(get(URL_THONG_KE).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
        mockMvc.perform(get(URL_GIAO_DICH).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get(URL_THONG_KE))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));
        mockMvc.perform(get(URL_GIAO_DICH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    void shouldReturnUnauthorizedOrForbiddenWhenServiceRejectsStaleAdminToken() throws Exception {
        when(thongKeService.getThongKe(1L, null, null, 0, 10))
                .thenThrow(new BusinessException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại hoặc không còn hiệu lực"));
        mockMvc.perform(get(URL_THONG_KE).with(user("ROLE_ADMIN")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Tài khoản không tồn tại hoặc không còn hiệu lực")));

        when(thongKeService.getChiTietGiaoDich(1L, null, null, 0, 10))
                .thenThrow(new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này"));
        mockMvc.perform(get(URL_GIAO_DICH).with(user("ROLE_ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Bạn không có quyền thực hiện chức năng này")));
    }

    @Test
    void shouldReturnBadRequestWhenQueryParamsAreInvalid() throws Exception {
        when(thongKeService.getThongKe(1L, 2026, 13, 0, 10))
                .thenThrow(BadRequestException.fieldError("thang", "Tháng thống kê phải từ 1 đến 12"));

        mockMvc.perform(get(URL_THONG_KE)
                        .param("nam", "2026")
                        .param("thang", "13")
                        .with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("thang")));

        mockMvc.perform(get(URL_THONG_KE)
                        .param("nam", "abc")
                        .with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("nam")));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienOrKhachHangGoiThongKeMoi() throws Exception {
        for (String url : List.of("/api/v1/thong-ke/so-sanh-nam", "/api/v1/thong-ke/nhan-vien")) {
            for (String vaiTro : List.of("ROLE_NHAN_VIEN", "ROLE_KHACH_HANG")) {
                mockMvc.perform(get(url).with(user(vaiTro)))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.success", is(false)));
            }
        }
        verify(thongKeService, never()).compareNam(any(), any(), any());
        verify(thongKeService, never()).getThongKeNhanVien(any(), any(), any());
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
