package com.codegym.bds_backend.common.log;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {
    private final RequestIdFilter filter = new RequestIdFilter();

    private String runFilter(String headerValue, MockHttpServletResponse response)
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/thong-bao");
        if (headerValue != null) {
            request.addHeader(RequestIdFilter.HEADER_REQUEST_ID, headerValue);
        }
        AtomicReference<String> requestIdTrongRequest = new AtomicReference<>();
        filter.doFilter(request, response, (req, res) -> {
            requestIdTrongRequest.set(MDC.get(RequestIdFilter.MDC_REQUEST_ID));
            MDC.put(RequestIdFilter.MDC_TAI_KHOAN_ID, "7");
        });
        assertThat(MDC.get(RequestIdFilter.MDC_REQUEST_ID)).isNull();
        assertThat(MDC.get(RequestIdFilter.MDC_TAI_KHOAN_ID)).isNull();
        assertThat(response.getHeader(RequestIdFilter.HEADER_REQUEST_ID)).isEqualTo(requestIdTrongRequest.get());
        return requestIdTrongRequest.get();
    }

    @Test
    @DisplayName("Không có header thì sinh UUID và trả trong response")
    void generateRequestIdKhiThieuHeader() throws Exception {
        String requestId = runFilter(null, new MockHttpServletResponse());
        assertThat(UUID.fromString(requestId)).isNotNull();
    }

    @Test
    @DisplayName("Header hợp lệ thì giữ nguyên")
    void keepRequestIdHopLe() throws Exception {
        String requestId = runFilter("abc-123-XYZ", new MockHttpServletResponse());
        assertThat(requestId).isEqualTo("abc-123-XYZ");
    }

    @Test
    @DisplayName("Header không hợp lệ thì thay bằng UUID")
    void replaceRequestIdKhongHopLe() throws Exception {
        for (String khongHopLe : new String[] {"abc 123", "abc\nlog-gia", "", "a".repeat(65), "abc_123"}) {
            String requestId = runFilter(khongHopLe, new MockHttpServletResponse());
            assertThat(requestId).isNotEqualTo(khongHopLe);
            assertThat(UUID.fromString(requestId)).isNotNull();
        }
    }
}
