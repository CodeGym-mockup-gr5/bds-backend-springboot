package com.codegym.bds_backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.codegym.bds_backend.common.log.RequestIdFilter;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.Async;

@SpringBootTest
class AsyncExecutorIntegrationTest {

    @Autowired
    private TacVuNen tacVuNen;

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void shouldChayAsyncTrenLuongAsyncVaGiuRequestIdCuaLuongGoi() throws Exception {
        MDC.put(RequestIdFilter.MDC_REQUEST_ID, "req-kiem-thu-123");
        MDC.put(RequestIdFilter.MDC_TAI_KHOAN_ID, "42");

        List<String> ketQua = tacVuNen.ghiNhanNguCanh().get();

        assertThat(ketQua.get(0)).startsWith("async-");
        assertThat(ketQua.get(1)).isEqualTo("req-kiem-thu-123");
        assertThat(ketQua.get(2)).isEqualTo("42");
        MDC.clear();
        assertThat(tacVuNen.ghiNhanNguCanh().get().get(1)).isNull();
    }

    @TestConfiguration
    static class CauHinhKiemThu {
        @Bean
        TacVuNen tacVuNen() {
            return new TacVuNen();
        }
    }

    static class TacVuNen {
        @Async
        public CompletableFuture<List<String>> ghiNhanNguCanh() {
            return CompletableFuture.completedFuture(Arrays.asList(
                    Thread.currentThread().getName(),
                    MDC.get(RequestIdFilter.MDC_REQUEST_ID),
                    MDC.get(RequestIdFilter.MDC_TAI_KHOAN_ID)));
        }
    }
}
