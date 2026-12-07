package com.codegym.bds_backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {
    private static final String TOKEN = "valid-token";
    private static final Long TAI_KHOAN_ID = 1L;

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(
                jwtService, tokenBlacklistService, new TaiKhoanHopLeChecker(taiKhoanRepository));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Token hợp lệ, tài khoản bình thường: Thiết lập Authentication trong SecurityContext")
    void shouldAuthenticateWhenTokenIsValidAndNotRevoked() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("admin", "ROLE_ADMIN");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoanNhanVien(false, null)));

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        JwtPrincipal principal = (JwtPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertEquals("admin", principal.username());
        assertEquals(200, response.getStatus());
    }

    @Test
    @DisplayName("Token hợp lệ, khách hàng bình thường: Thiết lập Authentication trong SecurityContext")
    void shouldAuthenticateKhachHangConHieuLuc() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("khach", "ROLE_KHACH_HANG");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoanKhachHang(false, null)));

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertEquals("khach", ((JwtPrincipal) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal()).username());
    }

    @Test
    @DisplayName("Tài khoản bị khóa: Trả 401 với code TAI_KHOAN_KHONG_HOP_LE và dừng FilterChain")
    void shouldReturn401WhenTaiKhoanBiKhoa() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("admin", "ROLE_ADMIN");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoanNhanVien(true, null)));

        filter.doFilterInternal(request, response, filterChain);

        assertTaiKhoanKhongHopLe(response);
    }

    @Test
    @DisplayName("Nhân viên đã bị xóa mềm: Trả 401 với code TAI_KHOAN_KHONG_HOP_LE")
    void shouldReturn401WhenNhanVienDaXoa() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("nhanvien", "ROLE_NHAN_VIEN");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoanNhanVien(false, LocalDateTime.now())));

        filter.doFilterInternal(request, response, filterChain);

        assertTaiKhoanKhongHopLe(response);
    }

    @Test
    @DisplayName("Khách hàng đã bị xóa mềm: Trả 401 với code TAI_KHOAN_KHONG_HOP_LE")
    void shouldReturn401WhenKhachHangDaXoa() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("khach", "ROLE_KHACH_HANG");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoanKhachHang(false, LocalDateTime.now())));

        filter.doFilterInternal(request, response, filterChain);

        assertTaiKhoanKhongHopLe(response);
    }

    @Test
    @DisplayName("Chủ sở hữu bị lọc bởi xóa mềm khi truy vấn: Trả 401 với code TAI_KHOAN_KHONG_HOP_LE")
    void shouldReturn401WhenChuSoHuuKhongConTonTai() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("khach", "ROLE_KHACH_HANG");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID)).thenReturn(Optional.of(new TaiKhoan()));

        filter.doFilterInternal(request, response, filterChain);

        assertTaiKhoanKhongHopLe(response);
    }

    @Test
    @DisplayName("Không tìm thấy tài khoản: Trả 401 với code TAI_KHOAN_KHONG_HOP_LE")
    void shouldReturn401WhenTaiKhoanKhongTonTai() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("admin", "ROLE_ADMIN");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID)).thenReturn(Optional.empty());

        filter.doFilterInternal(request, response, filterChain);

        assertTaiKhoanKhongHopLe(response);
    }

    @Test
    @DisplayName("Tài khoản bị khóa gọi API công khai: Vẫn trả 401 với code TAI_KHOAN_KHONG_HOP_LE")
    void shouldReturn401WhenTaiKhoanBiKhoaGoiApiCongKhai() throws ServletException, IOException {
        MockHttpServletRequest request = bearerRequest(TOKEN);
        request.setMethod("GET");
        request.setRequestURI("/api/v1/bat-dong-san");
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubValidToken("khach", "ROLE_KHACH_HANG");
        when(taiKhoanRepository.findWithChuSoHuuById(TAI_KHOAN_ID))
                .thenReturn(Optional.of(taiKhoanKhachHang(true, null)));

        filter.doFilterInternal(request, response, filterChain);

        assertTaiKhoanKhongHopLe(response);
    }

    @Test
    @DisplayName("Token đã bị revoke (logout): Không thiết lập Authentication, không tra DB")
    void shouldNotAuthenticateWhenTokenIsRevoked() throws ServletException, IOException {
        String token = "revoked-token";
        MockHttpServletRequest request = bearerRequest(token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(tokenBlacklistService.isRevoked(token)).thenReturn(true);

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(taiKhoanRepository);
    }

    @Test
    @DisplayName("Token sai hoặc hết hạn: Giữ hành vi cũ, không tra DB và tiếp tục FilterChain")
    void shouldContinueChainWhenTokenInvalid() throws ServletException, IOException {
        String token = "invalid-token";
        MockHttpServletRequest request = bearerRequest(token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(tokenBlacklistService.isRevoked(token)).thenReturn(false);
        when(jwtService.parse(token)).thenReturn(Optional.empty());

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(200, response.getStatus());
        verifyNoInteractions(taiKhoanRepository);
    }

    @Test
    @DisplayName("Không có header Authorization: Bỏ qua filter, không tra DB và tiếp tục FilterChain")
    void shouldContinueChainWhenNoAuthorizationHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(taiKhoanRepository);
    }

    private static MockHttpServletRequest bearerRequest(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        return request;
    }

    private void stubValidToken(String username, String role) {
        when(tokenBlacklistService.isRevoked(TOKEN)).thenReturn(false);
        when(jwtService.parse(TOKEN)).thenReturn(Optional.of(new JwtPrincipal(TAI_KHOAN_ID, username, List.of(role))));
    }

    private void assertTaiKhoanKhongHopLe(MockHttpServletResponse response) throws ServletException, IOException {
        verify(filterChain, never()).doFilter(any(), any());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_JSON_VALUE));
        String body = response.getContentAsString();
        assertTrue(body.contains("\"success\":false"));
        assertTrue(body.contains("\"code\":\"TAI_KHOAN_KHONG_HOP_LE\""));
        assertTrue(body.contains("\"message\":\"Tài khoản đã bị khóa hoặc không còn hiệu lực\""));
    }

    private static TaiKhoan taiKhoanNhanVien(boolean biKhoa, LocalDateTime deletedAt) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setDeletedAt(deletedAt);
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setNhanVien(nhanVien);
        taiKhoan.setBiKhoa(biKhoa);
        return taiKhoan;
    }

    private static TaiKhoan taiKhoanKhachHang(boolean biKhoa, LocalDateTime deletedAt) {
        KhachHang khachHang = new KhachHang();
        khachHang.setDeletedAt(deletedAt);
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setKhachHang(khachHang);
        taiKhoan.setBiKhoa(biKhoa);
        return taiKhoan;
    }
}
