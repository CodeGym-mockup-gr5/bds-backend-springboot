package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.codegym.bds_backend.thongbao.dto.ThongBaoRealtimeMessage;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class ThongBaoRealtimeListenerTest {
    private static final String DESTINATION = "/queue/thong-bao";
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 8, 9, 30);

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ThongBaoRealtimeListener listener;

    @Test
    void onThongBaoDaTao_guiChoTungTaiKhoanNhanVoiPayloadThongBaoMoi() {
        listener.onThongBaoDaTao(event(List.of(20L, 30L)));

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSendToUser(eq("20"), eq(DESTINATION), payloadCaptor.capture());
        verify(messagingTemplate).convertAndSendToUser(eq("30"), eq(DESTINATION), any(Object.class));
        verify(messagingTemplate, never()).convertAndSendToUser(eq("10"), any(), any(Object.class));

        ThongBaoRealtimeMessage payload = (ThongBaoRealtimeMessage) payloadCaptor.getValue();
        assertEquals("THONG_BAO_MOI", payload.loai());
        assertEquals(5L, payload.thongBaoId());
        assertEquals("Lịch họp tháng 12", payload.tenThongBao());
        assertEquals(LocalDate.of(2026, 12, 8), payload.ngay());
        assertEquals(CREATED_AT, payload.createdAt());
    }

    @Test
    void onThongBaoDaTao_guiLoiChoMotTaiKhoan_khongNemLoiVaVanGuiTaiKhoanKhac() {
        doThrow(new MessageDeliveryException("Lỗi kênh"))
                .when(messagingTemplate).convertAndSendToUser(eq("20"), eq(DESTINATION), any(Object.class));

        assertDoesNotThrow(() -> listener.onThongBaoDaTao(event(List.of(20L, 30L))));

        verify(messagingTemplate).convertAndSendToUser(eq("30"), eq(DESTINATION), any(Object.class));
    }

    @Test
    void onThongBaoDaTao_khongCoNguoiNhan_khongGui() {
        listener.onThongBaoDaTao(event(List.of()));

        verify(messagingTemplate, never()).convertAndSendToUser(any(), any(), any(Object.class));
    }

    private static ThongBaoDaTaoEvent event(List<Long> taiKhoanNhanIds) {
        return new ThongBaoDaTaoEvent(5L, "Lịch họp tháng 12", LocalDate.of(2026, 12, 8), CREATED_AT, taiKhoanNhanIds);
    }
}
