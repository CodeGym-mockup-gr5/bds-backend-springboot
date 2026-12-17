package com.codegym.bds_backend.common.log;

import com.codegym.bds_backend.auth.JwtPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class TaiKhoanMdcFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof JwtPrincipal principal) {
            MDC.put(RequestIdFilter.MDC_TAI_KHOAN_ID, String.valueOf(principal.userId()));
        }
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(RequestIdFilter.MDC_TAI_KHOAN_ID);
        }
    }
}
