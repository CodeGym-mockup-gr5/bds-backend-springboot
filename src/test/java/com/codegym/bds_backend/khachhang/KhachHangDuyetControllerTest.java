package com.codegym.bds_backend.khachhang;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.DuyetKhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangChoDuyetResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class KhachHangDuyetControllerTest {
    private static final String URL_CHO_DUYET = "/api/v1/khach-hang/cho-duyet";
    private static final String URL_DUYET = "/api/v1/khach-hang/{id}/duyet";
    private static final String URL_TU_CHOI = "/api/v1/khach-hang/{id}/tu-choi";

    @MockitoBean
    private KhachHangDuyetService khachHangDuyetService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldReturnDanhSachChoDuyetWhenAdminRequests() throws Exception {
        KhachHangChoDuyetResponse dong = new KhachHangChoDuyetResponse(
                12L, "KH012", "Nguyễn Văn An", "0912345678", "an@example.com", "001234567890", null);
        when(khachHangDuyetService.getDanhSachKhachHangChoDuyet(any(Pageable.class), any(JwtPrincipal.class)))
                .thenReturn(new PageResponse<>(List.of(dong), 0, 20, 1, 1));

        mockMvc.perform(get(URL_CHO_DUYET).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].id", is(12)))
                .andExpect(jsonPath("$.data.content[0].maKh", is("KH012")))
                .andExpect(jsonPath("$.data.content[0].hoTen", is("Nguyễn Văn An")))
                .andExpect(jsonPath("$.data.content[0].soDienThoai", is("0912345678")))
                .andExpect(jsonPath("$.data.content[0].email", is("an@example.com")))
                .andExpect(jsonPath("$.data.content[0].soCccd", is("001234567890")));
    }

    @Test
    void shouldApproveKhachHangWhenAdminRequests() throws Exception {
        when(khachHangDuyetService.approveKhachHang(eq(12L), any(JwtPrincipal.class)))
                .thenReturn(new DuyetKhachHangResponse(12L, "KH012", true, "DA_DUYET", null));

        mockMvc.perform(put(URL_DUYET, 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Duyệt khách hàng thành công")))
                .andExpect(jsonPath("$.data.trangThaiDuyet", is("DA_DUYET")));
    }

    @Test
    void shouldReturnNotFoundWhenKhachHangDoesNotExist() throws Exception {
        when(khachHangDuyetService.approveKhachHang(eq(99L), any(JwtPrincipal.class)))
                .thenThrow(new NotFoundException("Không tìm thấy khách hàng"));

        mockMvc.perform(put(URL_DUYET, 99L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Không tìm thấy khách hàng")));
    }

    @Test
    void shouldReturnConflictWhenKhachHangDaDuyet() throws Exception {
        when(khachHangDuyetService.approveKhachHang(eq(12L), any(JwtPrincipal.class)))
                .thenThrow(new BusinessException("Khách hàng không ở trạng thái chờ duyệt"));

        mockMvc.perform(put(URL_DUYET, 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Khách hàng không ở trạng thái chờ duyệt")));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienApproves() throws Exception {
        mockMvc.perform(put(URL_DUYET, 12L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(khachHangDuyetService, never()).approveKhachHang(any(), any());
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienViewsDanhSachChoDuyet() throws Exception {
        mockMvc.perform(get(URL_CHO_DUYET).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden());

        verify(khachHangDuyetService, never()).getDanhSachKhachHangChoDuyet(any(), any());
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangApproves() throws Exception {
        mockMvc.perform(put(URL_DUYET, 12L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden());

        verify(khachHangDuyetService, never()).approveKhachHang(any(), any());
    }

    @Test
    void shouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(put(URL_DUYET, 12L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));
        mockMvc.perform(get(URL_CHO_DUYET))
                .andExpect(status().isUnauthorized());

        verify(khachHangDuyetService, never()).approveKhachHang(any(), any());
        verify(khachHangDuyetService, never()).getDanhSachKhachHangChoDuyet(any(), any());
    }

    @Test
    void shouldRejectKhachHangWhenAdminRequests() throws Exception {
        when(khachHangDuyetService.rejectKhachHang(eq(12L), eq("Số CCCD không khớp với giấy tờ"),
                any(JwtPrincipal.class)))
                .thenReturn(new DuyetKhachHangResponse(
                        12L, "KH012", true, "TU_CHOI", "Số CCCD không khớp với giấy tờ"));

        mockMvc.perform(put(URL_TU_CHOI, 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\": \"  Số CCCD không khớp với giấy tờ  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Từ chối khách hàng thành công")))
                .andExpect(jsonPath("$.data.trangThaiDuyet", is("TU_CHOI")))
                .andExpect(jsonPath("$.data.lyDoTuChoi", is("Số CCCD không khớp với giấy tờ")));
    }

    @Test
    void shouldReturnConflictWhenRejectKhachHangNotChoDuyet() throws Exception {
        when(khachHangDuyetService.rejectKhachHang(eq(12L), any(), any(JwtPrincipal.class)))
                .thenThrow(new BusinessException("Khách hàng không ở trạng thái chờ duyệt"));

        mockMvc.perform(put(URL_TU_CHOI, 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\": \"Thiếu giấy tờ\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Khách hàng không ở trạng thái chờ duyệt")));
    }

    @Test
    void shouldReturnBadRequestWhenLyDoTuChoiBlank() throws Exception {
        mockMvc.perform(put(URL_TU_CHOI, 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("lyDo")))
                .andExpect(jsonPath("$.errors[0].message", is("Vui lòng nhập lý do từ chối")));

        verify(khachHangDuyetService, never()).rejectKhachHang(any(), any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenLyDoTuChoiTooLong() throws Exception {
        mockMvc.perform(put(URL_TU_CHOI, 12L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\": \"" + "a".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("lyDo")))
                .andExpect(jsonPath("$.errors[0].message", is("Lý do từ chối tối đa 255 ký tự")));

        verify(khachHangDuyetService, never()).rejectKhachHang(any(), any(), any());
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienRejects() throws Exception {
        mockMvc.perform(put(URL_TU_CHOI, 12L).with(user("ROLE_NHAN_VIEN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\": \"Thiếu giấy tờ\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(khachHangDuyetService, never()).rejectKhachHang(any(), any(), any());
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
