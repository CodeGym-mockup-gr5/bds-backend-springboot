package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BdsMoiConsumer {
    private final ThongBaoGoiYService thongBaoGoiYService;

    @KafkaListener(topics = KafkaConfig.TOPIC_BDS_MOI)
    public void onBdsMoi(BdsMoiEvent event) {
        thongBaoGoiYService.sendThongBaoBdsPhuHop(event);
    }
}
