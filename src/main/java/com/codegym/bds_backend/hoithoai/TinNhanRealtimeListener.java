package com.codegym.bds_backend.hoithoai;

import com.codegym.bds_backend.hoithoai.dto.TinNhanRealtimeMessage;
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
public class TinNhanRealtimeListener {
    public static final String DESTINATION_TIN_NHAN = "/queue/tin-nhan";

    private final SimpMessagingTemplate messagingTemplate;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTinNhanMoi(TinNhanMoiEvent event) {
        TinNhanRealtimeMessage payload = TinNhanRealtimeMessage.fromTinNhanMoi(event.tinNhan());
        int soLoi = 0;
        for (Long taiKhoanId : event.taiKhoanNhanIds()) {
            try {
                messagingTemplate.convertAndSendToUser(String.valueOf(taiKhoanId), DESTINATION_TIN_NHAN, payload);
            } catch (RuntimeException e) {
                soLoi++;
                log.warn("Không đẩy được tin nhắn id={} tới tài khoản id={}: {}",
                        event.tinNhan().id(), taiKhoanId, e.getMessage());
            }
        }
        log.info("Đẩy real-time tin nhắn id={} của hội thoại id={} tới {} tài khoản, lỗi {}",
                event.tinNhan().id(), event.tinNhan().hoiThoaiId(), event.taiKhoanNhanIds().size() - soLoi, soLoi);
    }
}
