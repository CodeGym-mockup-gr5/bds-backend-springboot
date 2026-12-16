package com.codegym.bds_backend.nhucau;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import com.codegym.bds_backend.nhucau.dto.ThongKeTrangThaiNhuCauResponse;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class NhuCauControllerTest {
    private static final String URL_DANH_SACH = "/api/v1/nhu-cau";
    private static final String URL_THONG_KE = "/api/v1/nhu-cau/thong-ke-trang-thai";
    private static final String URL_DUYET = "/api/v1/nhu-cau/{id}/duyet";
    private static final String URL_TU_CHOI = "/api/v1/nhu-cau/{id}/tu-choi";

    @MockitoBean
    private NhuCauService nhuCauService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static NhuCauResponse nhuCauResponse(TrangThaiNhuCau trangThai, String lyDo) {
        return new NhuCauResponse(501L, "NC501", 203L, "KH203", "Trần Thị Bình", LoaiBds.NHA_O,
                ViTri.TRUNG_TAM, new BigDecimal("50"), new BigDecimal("80"), null, null, null, trangThai, lyDo);
    }

    @Test
    void shouldReturnDanhSachNhuCauWhenNhanVienRequests() throws Exception {
        when(nhuCauService.findNhuCau(eq(1L), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(nhuCauResponse(TrangThaiNhuCau.DA_DUYET, null)), 0, 10, 1, 1));

        mockMvc.perform(get(URL_DANH_SACH).param("q", "nc5").with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content[0].maNc", is("NC501")))
                .andExpect(jsonPath("$.data.content[0].tenKhachHang", is("Trần Thị Bình")))
                .andExpect(jsonPath("$.data.content[0].trangThai", is("DA_DUYET")));
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangViewsDanhSachNhuCau() throws Exception {
        mockMvc.perform(get(URL_DANH_SACH).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauService, never()).findNhuCau(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturnThongKeWhenAdminRequests() throws Exception {
        when(nhuCauService.countNhuCauTheoTrangThai()).thenReturn(new ThongKeTrangThaiNhuCauResponse(8, 2, 5, 1));

        mockMvc.perform(get(URL_THONG_KE).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tatCa", is(8)))
                .andExpect(jsonPath("$.data.choDuyet", is(2)))
                .andExpect(jsonPath("$.data.daDuyet", is(5)))
                .andExpect(jsonPath("$.data.tuChoi", is(1)));
    }

    @Test
    void shouldReturnForbiddenWhenNhanVienViewsThongKe() throws Exception {
        mockMvc.perform(get(URL_THONG_KE).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden());

        verify(nhuCauService, never()).countNhuCauTheoTrangThai();
    }

    @Test
    void shouldApproveNhuCauWhenAdminRequests() throws Exception {
        when(nhuCauService.approveNhuCau(501L, 1L)).thenReturn(nhuCauResponse(TrangThaiNhuCau.DA_DUYET, null));

        mockMvc.perform(put(URL_DUYET, 501L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Duyệt nhu cầu thành công")))
                .andExpect(jsonPath("$.data.trangThai", is("DA_DUYET")));
    }

    @Test
    void shouldApproveNhuCauWhenNhanVienRequests() throws Exception {
        when(nhuCauService.approveNhuCau(501L, 1L)).thenReturn(nhuCauResponse(TrangThaiNhuCau.DA_DUYET, null));

        mockMvc.perform(put(URL_DUYET, 501L).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai", is("DA_DUYET")));
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangApproves() throws Exception {
        mockMvc.perform(put(URL_DUYET, 501L).with(user("ROLE_KHACH_HANG")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));

        verify(nhuCauService, never()).approveNhuCau(anyLong(), anyLong());
    }

    @Test
    void shouldReturnNotFoundWhenNhuCauKhongTonTai() throws Exception {
        when(nhuCauService.approveNhuCau(999L, 1L)).thenThrow(new NotFoundException("Không tìm thấy nhu cầu"));

        mockMvc.perform(put(URL_DUYET, 999L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Không tìm thấy nhu cầu")));
    }

    @Test
    void shouldReturnConflictWhenNhuCauKhongChoDuyet() throws Exception {
        when(nhuCauService.approveNhuCau(501L, 1L))
                .thenThrow(new BusinessException("Nhu cầu không ở trạng thái chờ duyệt"));

        mockMvc.perform(put(URL_DUYET, 501L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Nhu cầu không ở trạng thái chờ duyệt")));
    }

    @Test
    void shouldRejectNhuCauWhenAdminRequests() throws Exception {
        when(nhuCauService.rejectNhuCau(501L, "Thông tin không rõ ràng", 1L))
                .thenReturn(nhuCauResponse(TrangThaiNhuCau.TU_CHOI, "Thông tin không rõ ràng"));

        mockMvc.perform(put(URL_TU_CHOI, 501L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\":\"  Thông tin không rõ ràng \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Từ chối nhu cầu thành công")))
                .andExpect(jsonPath("$.data.trangThai", is("TU_CHOI")))
                .andExpect(jsonPath("$.data.lyDoTuChoi", is("Thông tin không rõ ràng")));
    }

    @Test
    void shouldReturnFieldErrorWhenLyDoRong() throws Exception {
        kiemTraLoiLyDo("{\"lyDo\":\"\"}");
        kiemTraLoiLyDo("{\"lyDo\":\"    \"}");
        kiemTraLoiLyDo("{}");
        kiemTraLoiLyDo("{\"lyDo\":\"" + "a".repeat(256) + "\"}");

        verify(nhuCauService, never()).rejectNhuCau(anyLong(), anyString(), anyLong());
    }

    @Test
    void shouldRejectNhuCauWhenNhanVienRequests() throws Exception {
        when(nhuCauService.rejectNhuCau(501L, "Lý do", 1L))
                .thenReturn(nhuCauResponse(TrangThaiNhuCau.TU_CHOI, "Lý do"));

        mockMvc.perform(put(URL_TU_CHOI, 501L).with(user("ROLE_NHAN_VIEN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\":\"Lý do\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai", is("TU_CHOI")));
    }

    @Test
    void shouldReturnForbiddenWhenKhachHangRejects() throws Exception {
        mockMvc.perform(put(URL_TU_CHOI, 501L).with(user("ROLE_KHACH_HANG"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\":\"Lý do\"}"))
                .andExpect(status().isForbidden());

        verify(nhuCauService, never()).rejectNhuCau(anyLong(), anyString(), anyLong());
    }

    @Test
    void shouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get(URL_DANH_SACH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));
    }

    private void kiemTraLoiLyDo(String body) throws Exception {
        mockMvc.perform(put(URL_TU_CHOI, 501L).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("lyDo")));
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
