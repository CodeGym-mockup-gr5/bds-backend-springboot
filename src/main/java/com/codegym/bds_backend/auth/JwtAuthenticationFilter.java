package com.codegym.bds_backend.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String BEARER_PREFIX = "Bearer ";
    static final String CODE_TAI_KHOAN_KHONG_HOP_LE = "TAI_KHOAN_KHONG_HOP_LE";
    static final String MSG_TAI_KHOAN_KHONG_HOP_LE = "Tài khoản đã bị khóa hoặc không còn hiệu lực";
    private static final String BODY_TAI_KHOAN_KHONG_HOP_LE = "{\"success\":false,\"data\":null,\"message\":\""
            + MSG_TAI_KHOAN_KHONG_HOP_LE + "\",\"errors\":null,\"code\":\"" + CODE_TAI_KHOAN_KHONG_HOP_LE + "\"}";

    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final TaiKhoanRepository taiKhoanRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<JwtPrincipal> principal = parsePrincipal(request);
        if (principal.isPresent()) {
            Long taiKhoanId = principal.get().userId();
            if (!isTaiKhoanHopLe(taiKhoanId)) {
                log.warn("Chặn request của tài khoản bị khóa hoặc không còn hiệu lực, id={}", taiKhoanId);
                writeTaiKhoanKhongHopLe(response);
                return;
            }
            var authorities = principal.get().roles().stream().map(SimpleGrantedAuthority::new).toList();
            SecurityContextHolder.getContext()
                    .setAuthentication(new UsernamePasswordAuthenticationToken(principal.get(), null, authorities));
        }
        chain.doFilter(request, response);
    }

    private Optional<JwtPrincipal> parsePrincipal(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (tokenBlacklistService.isRevoked(token)) {
            return Optional.empty();
        }
        return jwtService.parse(token);
    }

    private boolean isTaiKhoanHopLe(Long taiKhoanId) {
        if (taiKhoanId == null) {
            return false;
        }
        return taiKhoanRepository.findWithChuSoHuuById(taiKhoanId)
                .map(taiKhoan -> !taiKhoan.isBiKhoa() && taiKhoan.chuSoHuuConHieuLuc())
                .orElse(false);
    }

    private static void writeTaiKhoanKhongHopLe(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(BODY_TAI_KHOAN_KHONG_HOP_LE);
    }
}
