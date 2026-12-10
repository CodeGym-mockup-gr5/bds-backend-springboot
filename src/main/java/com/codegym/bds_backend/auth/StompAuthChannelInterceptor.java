package com.codegym.bds_backend.auth;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {
    private static final String BEARER_PREFIX = "Bearer ";
    static final String MSG_CHUA_DANG_NHAP = "Vui lòng đăng nhập";
    static final String MSG_TAI_KHOAN_KHONG_HOP_LE = JwtAuthenticationFilter.MSG_TAI_KHOAN_KHONG_HOP_LE;
    static final String MSG_KENH_KHONG_DUOC_PHEP = "Không được phép đăng ký kênh này";
    private static final String USER_DESTINATION_PREFIX = "/user/";

    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final TaiKhoanHopLeChecker taiKhoanHopLeChecker;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            checkDestinationSubscribe(accessor.getDestination());
            return message;
        }
        if (!StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }
        JwtPrincipal principal = parsePrincipal(accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION))
                .orElseThrow(() -> new MessageDeliveryException(MSG_CHUA_DANG_NHAP));
        Long taiKhoanId = principal.userId();
        if (!taiKhoanHopLeChecker.isTaiKhoanHopLe(taiKhoanId)) {
            log.warn("Từ chối kết nối WebSocket của tài khoản bị khóa hoặc không còn hiệu lực, id={}", taiKhoanId);
            throw new MessageDeliveryException(MSG_TAI_KHOAN_KHONG_HOP_LE);
        }
        var authorities = principal.roles().stream().map(SimpleGrantedAuthority::new).toList();
        accessor.setUser(new UsernamePasswordAuthenticationToken(String.valueOf(taiKhoanId), null, authorities));
        return message;
    }

    private void checkDestinationSubscribe(String destination) {
        if (destination == null || !destination.startsWith(USER_DESTINATION_PREFIX)) {
            log.warn("Từ chối đăng ký kênh WebSocket không được phép: {}", destination);
            throw new MessageDeliveryException(MSG_KENH_KHONG_DUOC_PHEP);
        }
    }

    private Optional<JwtPrincipal> parsePrincipal(String header) {
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (tokenBlacklistService.isRevoked(token)) {
            return Optional.empty();
        }
        return jwtService.parse(token);
    }
}
