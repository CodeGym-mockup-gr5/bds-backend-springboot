package com.codegym.bds_backend.nhucau;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauRequest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class NhuCauKhachHangControllerTest {
    private static final String URL_CUA_TOI = "/api/v1/khach-hang/me/nhu-cau";
    private static final String URL_CHO_KHACH = "/api/v1/khach-hang/{id}/nhu-cau";
    private static final String URL_GUI_LAI = "/api/v1/khach-hang/me/nhu-cau/{nhuCauId}";
    private static final String BODY_HOP_LE = """
            {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90,
             "giaMin":3000000000,"giaMax":5000000000,"ghiChu":"Gần trường"}
            """;

    @MockitoBean
    private NhuCauKhachHangService nhuCauKhachHangService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static NhuCauKhachHangResponse nhuCauResponse(TrangThaiNhuCau trangThai) {
        return new NhuCauKhachHangResponse(42L, "NC042", 203L, "KH203", LoaiBds.NHA_O, ViTri.TRUNG_TAM,
                new BigDecimal("60"), new BigDecimal("90"), 3_000_000_000L, 5_000_000_000L, "Gần trường",
                trangThai, null);
    }

    @Test
    void shouldCreateNhuCauCuaToiWhenKhachHangRequests() throws Exception {
        when(nhuCauKhachHangService.createNhuCauCuaToi(eq(1L), any(NhuCauRequest.class)))
                .thenReturn(nhuCauResponse(TrangThaiNhuCau.CHO_DUYET));

        mockMvc.perform(post(URL_CUA_TOI).with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Thêm nhu cầu thành công")))
                .andExpect(jsonPath("$.data.maNc", is("NC042")))
                .andExpect(jsonPath("$.data.trangThai", is("CHO_DUYET")));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienCreatesNhuCauCuaToi() throws Exception {
        mockMvc.perform(post(URL_CUA_TOI).with(user("ROLE_NHAN_VIEN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verifyNoInteractions(nhuCauKhachHangService);
    }

    @Test
    void shouldCreateNhuCauChoKhachWhenNhanVienRequests() throws Exception {
        when(nhuCauKhachHangService.createNhuCauChoKhachHang(eq(1L), eq(203L), any(NhuCauRequest.class)))
                .thenReturn(nhuCauResponse(TrangThaiNhuCau.DA_DUYET));

        mockMvc.perform(post(URL_CHO_KHACH, 203L).with(user("ROLE_NHAN_VIEN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai", is("DA_DUYET")));
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangCreatesNhuCauChoKhach() throws Exception {
        mockMvc.perform(post(URL_CHO_KHACH, 203L).with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isForbidden());

        verifyNoInteractions(nhuCauKhachHangService);
    }

    @Test
    void shouldResubmitNhuCauWhenKhachHangRequests() throws Exception {
        when(nhuCauKhachHangService.resubmitNhuCau(eq(1L), eq(42L), any(NhuCauRequest.class)))
                .thenReturn(nhuCauResponse(TrangThaiNhuCau.CHO_DUYET));

        mockMvc.perform(put(URL_GUI_LAI, 42L).with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Gửi lại nhu cầu thành công")))
                .andExpect(jsonPath("$.data.trangThai", is("CHO_DUYET")));
    }

    @Test
    void shouldReturnConflictWhenResubmitNhuCauKhongBiTuChoi() throws Exception {
        when(nhuCauKhachHangService.resubmitNhuCau(eq(1L), eq(42L), any(NhuCauRequest.class)))
                .thenThrow(new BusinessException("Chỉ sửa được nhu cầu bị từ chối"));

        mockMvc.perform(put(URL_GUI_LAI, 42L).with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Chỉ sửa được nhu cầu bị từ chối")));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienResubmits() throws Exception {
        mockMvc.perform(put(URL_GUI_LAI, 42L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_HOP_LE))
                .andExpect(status().isForbidden());

        verify(nhuCauKhachHangService, never()).resubmitNhuCau(anyLong(), anyLong(), any());
    }

    @Test
    void shouldDeleteNhuCauWhenKhachHangRequests() throws Exception {
        mockMvc.perform(delete(URL_GUI_LAI, 42L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Xóa nhu cầu thành công")));

        verify(nhuCauKhachHangService).deleteNhuCau(1L, 42L);
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienOrAdminDeletesNhuCau() throws Exception {
        mockMvc.perform(delete(URL_GUI_LAI, 42L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
        mockMvc.perform(delete(URL_GUI_LAI, 42L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauKhachHangService, never()).deleteNhuCau(anyLong(), anyLong());
    }

    @Test
    void shouldReturnUnauthorizedWhenChuaDangNhapDeletesNhuCau() throws Exception {
        mockMvc.perform(delete(URL_GUI_LAI, 42L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));

        verifyNoInteractions(nhuCauKhachHangService);
    }

    @Test
    void shouldReturnFieldErrorWhenThieuGia() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("giaMin")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("giaMax")));
    }

    @Test
    void shouldReturnFieldErrorWhenDienTichMaxNhoHonMin() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":90,"dienTichMax":60,
                 "giaMin":3000000000,"giaMax":5000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()", is(1)))
                .andExpect(jsonPath("$.errors[0].field", is("dienTichMax")))
                .andExpect(jsonPath("$.errors[0].message",
                        is("Diện tích tối đa phải lớn hơn hoặc bằng diện tích tối thiểu")));
    }

    @Test
    void shouldReturnFieldErrorWhenGiaMaxNhoHonMin() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90,
                 "giaMin":5000000000,"giaMax":3000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()", is(1)))
                .andExpect(jsonPath("$.errors[0].field", is("giaMax")))
                .andExpect(jsonPath("$.errors[0].message", is("Giá tối đa phải lớn hơn hoặc bằng giá tối thiểu")));
    }

    @Test
    void shouldReturnFieldErrorWhenGhiChuQuaDai() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90,
                 "giaMin":3000000000,"giaMax":5000000000,"ghiChu":"%s"}
                """.formatted("a".repeat(51)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("ghiChu")));
    }

    @Test
    void shouldReturnFieldErrorWhenDienTichQuaHaiChuSoThapPhan() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60.123,"dienTichMax":90,
                 "giaMin":3000000000,"giaMax":5000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()", is(1)))
                .andExpect(jsonPath("$.errors[0].field", is("dienTichMin")))
                .andExpect(jsonPath("$.errors[0].message",
                        is("Diện tích tối thiểu không quá 99.999.999 m² và tối đa 2 chữ số thập phân")));
    }

    @Test
    void shouldReturnFieldErrorWhenDienTichMaxQuaHaiChuSoThapPhan() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90.555,
                 "giaMin":3000000000,"giaMax":5000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()", is(1)))
                .andExpect(jsonPath("$.errors[0].field", is("dienTichMax")));
    }

    @Test
    void shouldReturnFieldErrorWhenDienTichMaxChinChuSoNguyen() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":123456789,
                 "giaMin":3000000000,"giaMax":5000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()", is(1)))
                .andExpect(jsonPath("$.errors[0].field", is("dienTichMax")))
                .andExpect(jsonPath("$.errors[0].message",
                        is("Diện tích tối đa không quá 99.999.999 m² và tối đa 2 chữ số thập phân")));
    }

    @Test
    void shouldReturnFieldErrorWhenDienTichMinChinChuSoNguyen() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":123456789,"dienTichMax":123456789,
                 "giaMin":3000000000,"giaMax":5000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("dienTichMin")));
    }

    @Test
    void shouldReturnFieldErrorWhenGiaMaxMuoiSauChuSo() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90,
                 "giaMin":3000000000,"giaMax":1000000000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()", is(1)))
                .andExpect(jsonPath("$.errors[0].field", is("giaMax")))
                .andExpect(jsonPath("$.errors[0].message", is("Giá tối đa không quá 15 chữ số")));
    }

    @Test
    void shouldReturnFieldErrorWhenGiaMinMuoiSauChuSo() throws Exception {
        guiTaoNhuCau("""
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":60,"dienTichMax":90,
                 "giaMin":1000000000000000,"giaMax":1000000000000000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("giaMin")))
                .andExpect(jsonPath("$.errors[*].message", hasItem("Giá tối thiểu không quá 15 chữ số")));
    }

    private ResultActions guiTaoNhuCau(String body) throws Exception {
        ResultActions ketQua = mockMvc.perform(post(URL_CUA_TOI).with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.success", is(false)));
        verify(nhuCauKhachHangService, never()).createNhuCauCuaToi(anyLong(), any());
        return ketQua;
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
