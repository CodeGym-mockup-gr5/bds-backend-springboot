package com.codegym.bds_backend.khachhang;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class KhachHangControllerTest {
    private static final String BASE_URL = "/api/v1/khach-hang";

    @MockitoBean
    private KhachHangService khachHangService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldReturnListWhenNhanVienRequests() throws Exception {
        KhachHangListItemResponse item = new KhachHangListItemResponse(
                12L, "KH012", "Nguyễn Văn An", true, false, TrangThaiDuyet.DA_DUYET, null,
                "0912345678", "an@example.com");
        when(khachHangService.findDanhSachKhachHang(any(), any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(item), 0, 20, 1, 1));

        mockMvc.perform(get(BASE_URL).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content[0].maKh", is("KH012")))
                .andExpect(jsonPath("$.data.content[0].soDienThoai", is("0912345678")))
                .andExpect(jsonPath("$.data.content[0].soCccd").doesNotExist());
    }

    @Test
    void shouldReturnLyDoTuChoiInListAndDetail() throws Exception {
        KhachHangListItemResponse item = new KhachHangListItemResponse(
                211L, "KH211", "Trịnh Văn Sơn", true, true, TrangThaiDuyet.TU_CHOI,
                "Số CCCD không khớp với giấy tờ", "0987000211", "son.tv@example.com");
        when(khachHangService.findDanhSachKhachHang(any(), any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(item), 0, 20, 1, 1));
        KhachHangResponse detail = new KhachHangResponse(
                211L, "KH211", "Trịnh Văn Sơn", true, true, TrangThaiDuyet.TU_CHOI,
                "Số CCCD không khớp với giấy tờ", null, null, null, "0987000211",
                "son.tv@example.com", "001089000211", 211L, "kh211", true);
        when(khachHangService.findKhachHangById(eq(211L), any())).thenReturn(detail);

        mockMvc.perform(get(BASE_URL).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].trangThaiDuyet", is("TU_CHOI")))
                .andExpect(jsonPath("$.data.content[0].lyDoTuChoi", is("Số CCCD không khớp với giấy tờ")));
        mockMvc.perform(get(BASE_URL + "/{id}", 211L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiDuyet", is("TU_CHOI")))
                .andExpect(jsonPath("$.data.lyDoTuChoi", is("Số CCCD không khớp với giấy tờ")));
    }

    @Test
    void shouldReturnDetailWhenAdminRequests() throws Exception {
        KhachHangResponse detail = new KhachHangResponse(
                12L, "KH012", "Nguyễn Văn An", true, true, TrangThaiDuyet.DA_DUYET, null,
                LocalDate.of(1995, 5, 20), GioiTinh.NAM, "Hà Nội", "0912345678",
                "an@example.com", "001234567890", 50L, "kh012", true);
        when(khachHangService.findKhachHangById(eq(12L), any())).thenReturn(detail);

        mockMvc.perform(get(BASE_URL + "/{id}", 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.maKh", is("KH012")))
                .andExpect(jsonPath("$.data.soDienThoai", is("0912345678")))
                .andExpect(jsonPath("$.data.soCccd", is("001234567890")))
                .andExpect(jsonPath("$.data.tenDangNhap", is("kh012")));
    }

    @Test
    void shouldReturnDetailWithNullCccdWhenNhanVienRequests() throws Exception {
        KhachHangResponse detail = new KhachHangResponse(
                12L, "KH012", "Nguyễn Văn An", true, true, TrangThaiDuyet.DA_DUYET, null,
                LocalDate.of(1995, 5, 20), GioiTinh.NAM, "Hà Nội", "0912345678",
                "an@example.com", null, 50L, "kh012", true);
        when(khachHangService.findKhachHangById(eq(12L), any())).thenReturn(detail);

        mockMvc.perform(get(BASE_URL + "/{id}", 12L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soDienThoai", is("0912345678")))
                .andExpect(jsonPath("$.data.email", is("an@example.com")))
                .andExpect(jsonPath("$.data.soCccd", nullValue()));
    }

    @Test
    void shouldReturnNotFoundWhenDetailMissing() throws Exception {
        when(khachHangService.findKhachHangById(eq(99L), any()))
                .thenThrow(new NotFoundException("Không tìm thấy khách hàng"));

        mockMvc.perform(get(BASE_URL + "/{id}", 99L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không tìm thấy khách hàng")));
    }

    @Test
    void shouldCreateKhachHangWhenNhanVienSubmitsValidPayload() throws Exception {
        KhachHangResponse res = new KhachHangResponse(
                15L, "KH015", "Nguyễn Văn An", true, false, TrangThaiDuyet.DA_DUYET, null,
                LocalDate.of(1995, 5, 20), GioiTinh.NAM, "Hà Nội", null,
                "an@example.com", "001234567890", null, null, null);
        when(khachHangService.createKhachHang(any(), any())).thenReturn(res);

        String body = """
                {
                  "hoTen": "Nguyễn Văn An",
                  "laKhMua": true,
                  "laKhBan": false,
                  "ngaySinh": "1995-05-20",
                  "gioiTinh": "NAM",
                  "diaChi": "Hà Nội",
                  "soDienThoai": "0912345678",
                  "email": "an@example.com",
                  "soCccd": "001234567890"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .with(user("ROLE_NHAN_VIEN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.maKh", is("KH015")));
    }

    @Test
    void shouldReturnBadRequestWhenPhoneInvalidOnCreate() throws Exception {
        String body = """
                {
                  "hoTen": "Nguyễn Văn An",
                  "laKhMua": true,
                  "laKhBan": false,
                  "soDienThoai": "12345"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .with(user("ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));

        verify(khachHangService, never()).createKhachHang(any(), any());
    }

    @Test
    void shouldAllowAdminToUpdateAndDeleteKhachHang() throws Exception {
        KhachHangResponse res = new KhachHangResponse(
                12L, "KH012", "Nguyễn Văn Bình", true, true, TrangThaiDuyet.DA_DUYET, null,
                LocalDate.of(1990, 1, 1), GioiTinh.NAM, "Đà Nẵng", "0988777666",
                "binh@example.com", "001234567890", null, null, null);
        when(khachHangService.updateKhachHang(eq(12L), any(), any())).thenReturn(res);

        String body = """
                {
                  "hoTen": "Nguyễn Văn Bình",
                  "laKhMua": true,
                  "laKhBan": true,
                  "soDienThoai": "0988777666",
                  "email": "binh@example.com"
                }
                """;

        mockMvc.perform(put(BASE_URL + "/{id}", 12L)
                        .with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soDienThoai", is("0988777666")));

        mockMvc.perform(delete(BASE_URL + "/{id}", 12L)
                        .with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Xóa khách hàng thành công")));
    }

    @Test
    void shouldReturnConflictWhenDeletingKhachHangWithActiveTransaction() throws Exception {
        doThrow(new BusinessException(HttpStatus.CONFLICT, "Khách hàng đang có giao dịch, không thể xóa"))
                .when(khachHangService).deleteKhachHang(eq(12L), any());

        mockMvc.perform(delete(BASE_URL + "/{id}", 12L)
                        .with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Khách hàng đang có giao dịch, không thể xóa")));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienUpdatesOrDeletesKhachHang() throws Exception {
        String body = """
                {
                  "hoTen": "Nguyễn Văn Bình",
                  "laKhMua": true,
                  "laKhBan": false,
                  "soDienThoai": "0988777666"
                }
                """;

        mockMvc.perform(put(BASE_URL + "/{id}", 12L)
                        .with(user("ROLE_NHAN_VIEN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete(BASE_URL + "/{id}", 12L)
                        .with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden());

        verify(khachHangService, never()).updateKhachHang(any(), any(), any());
        verify(khachHangService, never()).deleteKhachHang(any(), any());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRequestsListOrDetailOrCreate() throws Exception {
        mockMvc.perform(get(BASE_URL).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(BASE_URL + "/{id}", 12L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(BASE_URL)
                        .with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hoTen\":\"An\",\"laKhMua\":true,\"laKhBan\":false,\"soDienThoai\":\"0912345678\"}"))
                .andExpect(status().isForbidden());

        verify(khachHangService, never()).findDanhSachKhachHang(any(), any(), any(), any());
        verify(khachHangService, never()).findKhachHangById(any(), any());
        verify(khachHangService, never()).createKhachHang(any(), any());
    }

    @Test
    void shouldReturnUnauthorizedWhenAnonymousRequests() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(BASE_URL + "/{id}", 12L))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete(BASE_URL + "/{id}", 12L))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> roleList = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", roleList);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, roleList.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
