package com.codegym.bds_backend.thongbao;

import com.codegym.bds_backend.thongbao.dto.ThongBaoRealtimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ThongBaoRealtimeListener {
    public static final String DESTINATION_THONG_BAO = "/queue/thong-bao";

    private final SimpMessagingTemplate messagingTemplate;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onThongBaoDaTao(ThongBaoDaTaoEvent event) {
        ThongBaoRealtimeMessage payload = ThongBaoRealtimeMessage.fromThongBaoMoi(event);
        int soLoi = 0;
        for (Long taiKhoanId : event.taiKhoanNhanIds()) {
            try {
                messagingTemplate.convertAndSendToUser(String.valueOf(taiKhoanId), DESTINATION_THONG_BAO, payload);
            } catch (RuntimeException e) {
                soLoi++;
                log.warn("Không đẩy được thông báo id={} tới tài khoản id={}: {}",
                        event.thongBaoId(), taiKhoanId, e.getMessage());
            }
        }
        log.info("Đẩy real-time thông báo id={} tới {} tài khoản, lỗi {}",
                event.thongBaoId(), event.taiKhoanNhanIds().size() - soLoi, soLoi);
    }
}
