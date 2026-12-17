package com.codegym.bds_backend.common.kafka;

import com.codegym.bds_backend.config.KafkaConfig;
import com.codegym.bds_backend.goiy.BdsMoiEvent;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaSuKienPublisher {
    private final KafkaTemplate<Object, Object> kafkaTemplate;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBdsMoi(BdsMoiEvent event) {
        send(KafkaConfig.TOPIC_BDS_MOI, String.valueOf(event.batDongSanId()), event);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNhatKy(NhatKyEvent event) {
        String key = event.taiKhoanId() != null ? String.valueOf(event.taiKhoanId()) : event.tenDangNhap();
        send(KafkaConfig.TOPIC_NHAT_KY, key, event);
    }

    private void send(String topic, String key, Object suKien) {
        try {
            kafkaTemplate.send(topic, key, suKien).whenComplete((ketQua, loi) -> {
                if (loi != null) {
                    log.error("Gửi sự kiện Kafka thất bại topic={} key={}: {}", topic, key, loi.getMessage());
                }
            });
        } catch (RuntimeException e) {
            log.error("Gửi sự kiện Kafka thất bại topic={} key={}: {}", topic, key, e.getMessage());
        }
    }
}
