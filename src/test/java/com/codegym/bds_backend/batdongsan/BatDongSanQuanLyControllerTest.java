package com.codegym.bds_backend.batdongsan;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.JwtService;
import com.codegym.bds_backend.auth.TokenBlacklistService;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLyItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLySearchRequest;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.GlobalExceptionHandler;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.config.AppConfig;
import com.codegym.bds_backend.config.SecurityConfig;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = BatDongSanQuanLyController.class)
@Import({SecurityConfig.class, AppConfig.class, GlobalExceptionHandler.class})
class BatDongSanQuanLyControllerTest {

    private static final String URL_QUAN_LY = "/api/v1/bat-dong-san/quan-ly";
    private static final String URL_DELETE = "/api/v1/bat-dong-san/{id}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BatDongSanQuanLyService batDongSanQuanLyService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @Test
    void shouldReturnListWhenAdminFiltersByCodeAndMultipleStatuses() throws Exception {
        BatDongSanQuanLyItemResponse item = new BatDongSanQuanLyItemResponse(
                301L, "BDS301", 201L, "KH201", "Nguyễn Văn An", TinhTrangBds.CO_SAN,
                LocalDate.of(2026, 11, 20));
        when(batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                eq(1L),
                eq(new BatDongSanQuanLySearchRequest(
                        "BDS301", "KH201", Set.of(TinhTrangBds.CO_SAN, TinhTrangBds.DA_BAN), 0, 10, null))))
                .thenReturn(new PageResponse<>(List.of(item), 0, 10, 1L, 1));

        mockMvc.perform(get(URL_QUAN_LY)
                        .param("maBds", "BDS301")
                        .param("maKh", "KH201")
                        .param("tinhTrang", "CO_SAN", "DA_BAN")
                        .param("page", "0")
                        .param("size", "10")
                        .with(user("ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content[0].maBds", is("BDS301")))
                .andExpect(jsonPath("$.data.content[0].maKh", is("KH201")))
                .andExpect(jsonPath("$.data.content[0].tinhTrang", is("CO_SAN")));
    }

    @Test
    void shouldAllowNhanVienToViewAdminPropertyList() throws Exception {
        when(batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(eq(1L), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 10, 0L, 0));

        mockMvc.perform(get(URL_QUAN_LY).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestRequestsAdminPropertyList() throws Exception {
        mockMvc.perform(get(URL_QUAN_LY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Vui lòng đăng nhập")));

        verify(batDongSanQuanLyService, never()).findDanhSachBatDongSanQuanLy(any(), any());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRequestsAdminPropertyList() throws Exception {
        mockMvc.perform(get(URL_QUAN_LY).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(batDongSanQuanLyService, never()).findDanhSachBatDongSanQuanLy(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenTinhTrangIsInvalid() throws Exception {
        mockMvc.perform(get(URL_QUAN_LY)
                        .param("tinhTrang", "KHONG_HOP_LE")
                        .with(user("ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("tinhTrang")));
    }

    @Test
    void shouldDeletePropertyWhenAdminRequests() throws Exception {
        doNothing().when(batDongSanQuanLyService).deleteBatDongSan(1L, 304L);

        mockMvc.perform(delete(URL_DELETE, 304L).with(user("ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Xóa bất động sản thành công")));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienOrKhachHangDeletesProperty() throws Exception {
        mockMvc.perform(delete(URL_DELETE, 304L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        mockMvc.perform(delete(URL_DELETE, 304L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(batDongSanQuanLyService, never()).deleteBatDongSan(any(), any());
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestDeletesProperty() throws Exception {
        mockMvc.perform(delete(URL_DELETE, 304L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));

        verify(batDongSanQuanLyService, never()).deleteBatDongSan(any(), any());
    }

    @Test
    void shouldReturnNotFoundAndConflictWhenDeleteFailsByBusinessRule() throws Exception {
        doThrow(new NotFoundException("Không tìm thấy bất động sản"))
                .when(batDongSanQuanLyService).deleteBatDongSan(1L, 999L);

        mockMvc.perform(delete(URL_DELETE, 999L).with(user("ROLE_ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không tìm thấy bất động sản")));

        doThrow(new BusinessException(HttpStatus.CONFLICT, "Không thể xóa bất động sản đã bán"))
                .when(batDongSanQuanLyService).deleteBatDongSan(1L, 301L);

        mockMvc.perform(delete(URL_DELETE, 301L).with(user("ROLE_ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không thể xóa bất động sản đã bán")));
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
