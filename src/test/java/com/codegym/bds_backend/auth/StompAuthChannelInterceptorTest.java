package com.codegym.bds_backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

@ExtendWith(MockitoExtension.class)
class StompAuthChannelInterceptorTest {
    private static final String TOKEN = "valid-token";
    private static final Long TAI_KHOAN_ID = 7L;

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @Mock
    private TaiKhoanHopLeChecker taiKhoanHopLeChecker;

    private final MessageChannel channel = mock(MessageChannel.class);
    private StompAuthChannelInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new StompAuthChannelInterceptor(jwtService, tokenBlacklistService, taiKhoanHopLeChecker);
    }

    @Test
    @DisplayName("CONNECT hợp lệ: Gán Principal có tên là id tài khoản kèm vai trò")
    void shouldSetPrincipalWhenConnectHopLe() {
        stubValidToken();
        when(taiKhoanHopLeChecker.isTaiKhoanHopLe(TAI_KHOAN_ID)).thenReturn(true);

        Message<?> result = interceptor.preSend(connectMessage("Bearer " + TOKEN), channel);

        Principal user = MessageHeaderAccessor.getAccessor(result, StompHeaderAccessor.class).getUser();
        assertEquals("7", user.getName());
        List<String> roles = ((Authentication) user).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList();
        assertEquals(List.of("ROLE_KHACH_HANG"), roles);
    }

    @Test
    @DisplayName("CONNECT không có header Authorization: Từ chối, không tra tài khoản")
    void shouldRejectWhenKhongCoToken() {
        MessageDeliveryException ex = assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage(null), channel));

        assertEquals(StompAuthChannelInterceptor.MSG_CHUA_DANG_NHAP, ex.getMessage());
        verifyNoInteractions(jwtService, taiKhoanHopLeChecker);
    }

    @Test
    @DisplayName("CONNECT với header không phải Bearer: Từ chối")
    void shouldRejectWhenHeaderKhongPhaiBearer() {
        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Basic abc"), channel));
        verifyNoInteractions(jwtService, taiKhoanHopLeChecker);
    }

    @Test
    @DisplayName("CONNECT với token sai hoặc hết hạn: Từ chối, không tra tài khoản")
    void shouldRejectWhenTokenSai() {
        when(tokenBlacklistService.isRevoked("bad-token")).thenReturn(false);
        when(jwtService.parse("bad-token")).thenReturn(Optional.empty());

        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer bad-token"), channel));
        verifyNoInteractions(taiKhoanHopLeChecker);
    }

    @Test
    @DisplayName("CONNECT với token đã đăng xuất: Từ chối")
    void shouldRejectWhenTokenDaThuHoi() {
        when(tokenBlacklistService.isRevoked(TOKEN)).thenReturn(true);

        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer " + TOKEN), channel));
        verifyNoInteractions(jwtService, taiKhoanHopLeChecker);
    }

    @Test
    @DisplayName("CONNECT của tài khoản bị khóa hoặc đã xóa: Từ chối với thông báo tài khoản không hợp lệ")
    void shouldRejectWhenTaiKhoanKhongHopLe() {
        stubValidToken();
        when(taiKhoanHopLeChecker.isTaiKhoanHopLe(TAI_KHOAN_ID)).thenReturn(false);

        MessageDeliveryException ex = assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer " + TOKEN), channel));

        assertEquals(StompAuthChannelInterceptor.MSG_TAI_KHOAN_KHONG_HOP_LE, ex.getMessage());
    }

    @Test
    @DisplayName("SUBSCRIBE /user/queue/thong-bao: Cho qua, không kiểm tra token")
    void shouldAcceptSubscribeKenhCaNhan() {
        Message<byte[]> message = subscribeMessage("/user/queue/thong-bao");

        Message<?> result = interceptor.preSend(message, channel);

        assertSame(message, result);
        assertNull(MessageHeaderAccessor.getAccessor(result, StompHeaderAccessor.class).getUser());
        verifyNoInteractions(jwtService, tokenBlacklistService, taiKhoanHopLeChecker);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/queue/thong-bao", "/topic/thong-bao", "/user", "/app/user/queue/thong-bao"})
    @DisplayName("SUBSCRIBE kênh không bắt đầu bằng /user/: Từ chối")
    void shouldRejectSubscribeKenhKhongPhaiCaNhan(String destination) {
        MessageDeliveryException ex = assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(subscribeMessage(destination), channel));

        assertEquals(StompAuthChannelInterceptor.MSG_KENH_KHONG_DUOC_PHEP, ex.getMessage());
    }

    @Test
    @DisplayName("SUBSCRIBE không có destination: Từ chối")
    void shouldRejectSubscribeKhongCoDestination() {
        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(subscribeMessage(null), channel));
    }

    @Test
    @DisplayName("Lệnh khác CONNECT và SUBSCRIBE: Cho qua, không kiểm tra")
    void shouldPassThroughLenhKhac() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setDestination("/app/bat-ky");
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertSame(message, interceptor.preSend(message, channel));
        verifyNoInteractions(jwtService, tokenBlacklistService, taiKhoanHopLeChecker);
    }

    private void stubValidToken() {
        when(tokenBlacklistService.isRevoked(TOKEN)).thenReturn(false);
        when(jwtService.parse(TOKEN)).thenReturn(
                Optional.of(new JwtPrincipal(TAI_KHOAN_ID, "khach", List.of("ROLE_KHACH_HANG"))));
    }

    private static Message<byte[]> subscribeMessage(String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        if (destination != null) {
            accessor.setDestination(destination);
        }
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private static Message<byte[]> connectMessage(String authorization) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authorization != null) {
            accessor.addNativeHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
