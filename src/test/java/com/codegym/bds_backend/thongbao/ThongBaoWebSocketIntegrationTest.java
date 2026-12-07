package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.JwtService;
import com.codegym.bds_backend.auth.TaiKhoanHopLeChecker;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ThongBaoWebSocketIntegrationTest {
    private static final Long TAI_KHOAN_NHAN_ID = 990001L;
    private static final String DESTINATION = "/user/queue/thong-bao";

    @LocalServerPort
    private int port;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private SimpUserRegistry simpUserRegistry;

    @MockitoBean
    private TaiKhoanHopLeChecker taiKhoanHopLeChecker;

    private WebSocketStompClient stompClient;
    private StompSession session;

    @BeforeEach
    void setUp() {
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
    }

    @AfterEach
    void tearDown() {
        if (session != null && session.isConnected()) {
            session.disconnect();
        }
        stompClient.stop();
    }

    @Test
    void connectHopLe_dangKyQueueThongBao_nhanThongBaoMoiSauKhiCommit() throws Exception {
        when(taiKhoanHopLeChecker.isTaiKhoanHopLe(TAI_KHOAN_NHAN_ID)).thenReturn(true);
        String token = jwtService.generateToken(
                new JwtPrincipal(TAI_KHOAN_NHAN_ID, "ws-test", List.of("ROLE_KHACH_HANG")));
        session = connect("Bearer " + token, new StompSessionHandlerAdapter() { })
                .get(5, TimeUnit.SECONDS);
        BlockingQueue<String> nhanDuoc = new LinkedBlockingQueue<>();
        session.subscribe(DESTINATION, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                nhanDuoc.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });
        choDenKhiDaDangKy(String.valueOf(TAI_KHOAN_NHAN_ID));

        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                eventPublisher.publishEvent(new ThongBaoDaTaoEvent(
                        777L, "Thông báo real-time", LocalDate.of(2026, 12, 8),
                        LocalDateTime.of(2026, 12, 8, 9, 30), List.of(TAI_KHOAN_NHAN_ID))));

        String json = nhanDuoc.poll(5, TimeUnit.SECONDS);
        assertNotNull(json, "Không nhận được thông báo qua WebSocket");
        assertTrue(json.contains("\"loai\":\"THONG_BAO_MOI\""), json);
        assertTrue(json.contains("\"thongBaoId\":777"), json);
        assertTrue(json.contains("\"tenThongBao\":\"Thông báo real-time\""), json);
        assertTrue(json.contains("\"ngay\":\"2026-12-08\""), json);
    }

    @Test
    void connectKhongCoToken_biTuChoi() throws Exception {
        CompletableFuture<String> loi = new CompletableFuture<>();

        CompletableFuture<StompSession> ketNoi = connect(null, errorCapturingHandler(loi));

        assertThrows(ExecutionException.class, () -> ketNoi.get(5, TimeUnit.SECONDS));
        assertEquals("Vui lòng đăng nhập", loi.get(5, TimeUnit.SECONDS));
    }

    @Test
    void connectTokenSai_biTuChoi() throws Exception {
        CompletableFuture<String> loi = new CompletableFuture<>();

        CompletableFuture<StompSession> ketNoi = connect("Bearer token-sai", errorCapturingHandler(loi));

        assertThrows(ExecutionException.class, () -> ketNoi.get(5, TimeUnit.SECONDS));
        assertEquals("Vui lòng đăng nhập", loi.get(5, TimeUnit.SECONDS));
    }

    private CompletableFuture<StompSession> connect(String authorization, StompSessionHandlerAdapter handler) {
        StompHeaders connectHeaders = new StompHeaders();
        if (authorization != null) {
            connectHeaders.add(HttpHeaders.AUTHORIZATION, authorization);
        }
        return stompClient.connectAsync(
                "ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), connectHeaders, handler);
    }

    private static StompSessionHandlerAdapter errorCapturingHandler(CompletableFuture<String> loi) {
        return new StompSessionHandlerAdapter() {
            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                loi.complete(headers.getFirst("message"));
            }
        };
    }

    private void choDenKhiDaDangKy(String userName) throws InterruptedException {
        long hetHan = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < hetHan) {
            SimpUser user = simpUserRegistry.getUser(userName);
            if (user != null && !user.getSessions().isEmpty()
                    && user.getSessions().iterator().next().getSubscriptions().stream()
                            .anyMatch(sub -> DESTINATION.equals(sub.getDestination()))) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Phiên STOMP chưa đăng ký " + DESTINATION);
    }
}
