package com.codegym.bds_backend.common.log;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.OutputStreamAppender;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LogPatternTest {

    private static String encode(String message, Throwable loi) throws Exception {
        LoggerContext context = new LoggerContext();
        context.setMDCAdapter(new LogbackMDCAdapter());
        JoranConfigurator configurator = new JoranConfigurator();
        configurator.setContext(context);
        configurator.doConfigure(LogPatternTest.class.getResource("/logback-spring.xml"));
        ch.qos.logback.classic.Logger logger = context.getLogger("com.codegym.bds_backend.auth.AuthService");
        OutputStreamAppender<ILoggingEvent> console =
                (OutputStreamAppender<ILoggingEvent>) context.getLogger("ROOT").getAppender("CONSOLE");
        LoggingEvent event = new LoggingEvent(
                logger.getClass().getName(), logger, Level.WARN, message, loi, null);
        String dong = new String(console.getEncoder().encode(event), StandardCharsets.UTF_8);
        context.stop();
        return dong;
    }

    @Test
    @DisplayName("Message có xuống dòng chỉ ra đúng một dòng log")
    void replaceXuongDongTrongMessage() throws Exception {
        String dong = encode("tenDangNhap=abc\r\n2026-01-01 INFO dong gia", null);
        assertThat(dong).endsWith(System.lineSeparator());
        assertThat(dong.strip()).doesNotContain("\n").doesNotContain("\r");
        assertThat(dong).contains("tenDangNhap=abc__2026-01-01 INFO dong gia");
    }

    @Test
    @DisplayName("Stack trace của exception vẫn in nhiều dòng")
    void keepStackTraceNhieuDong() throws Exception {
        String dong = encode("Lỗi hệ thống", new IllegalStateException("loi thu"));
        assertThat(dong.strip().lines().count()).isGreaterThan(1);
        assertThat(dong).contains("java.lang.IllegalStateException: loi thu");
    }
}
