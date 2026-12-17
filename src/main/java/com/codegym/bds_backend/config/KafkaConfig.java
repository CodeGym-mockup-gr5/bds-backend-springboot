package com.codegym.bds_backend.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {
    public static final String TOPIC_BDS_MOI = "realia.bds-moi";
    public static final String TOPIC_NHAT_KY = "realia.nhat-ky";
    private static final String HAU_TO_DLT = ".DLT";
    private static final int SO_PARTITION = 3;
    private static final long KHOANG_CHO_THU_LAI_MS = 1000L;
    private static final long SO_LAN_THU_LAI = 3L;

    @Bean
    public NewTopic topicBdsMoi() {
        return TopicBuilder.name(TOPIC_BDS_MOI).partitions(SO_PARTITION).build();
    }

    @Bean
    public NewTopic topicBdsMoiDlt() {
        return TopicBuilder.name(TOPIC_BDS_MOI + HAU_TO_DLT).partitions(SO_PARTITION).build();
    }

    @Bean
    public NewTopic topicNhatKy() {
        return TopicBuilder.name(TOPIC_NHAT_KY).partitions(SO_PARTITION).build();
    }

    @Bean
    public NewTopic topicNhatKyDlt() {
        return TopicBuilder.name(TOPIC_NHAT_KY + HAU_TO_DLT).partitions(SO_PARTITION).build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        return new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(kafkaTemplate),
                new FixedBackOff(KHOANG_CHO_THU_LAI_MS, SO_LAN_THU_LAI));
    }
}
