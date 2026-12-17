package com.codegym.bds_backend.nhatky;

import com.codegym.bds_backend.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NhatKyConsumer {
    private final NhatKyService nhatKyService;

    @KafkaListener(topics = KafkaConfig.TOPIC_NHAT_KY)
    public void onNhatKy(NhatKyEvent event) {
        nhatKyService.saveNhatKy(event);
    }
}
