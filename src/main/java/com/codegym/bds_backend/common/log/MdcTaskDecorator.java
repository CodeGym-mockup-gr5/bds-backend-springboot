package com.codegym.bds_backend.common.log;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

public class MdcTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        Map<String, String> mdcLuongGoi = MDC.getCopyOfContextMap();
        return () -> {
            if (mdcLuongGoi != null) {
                MDC.setContextMap(mdcLuongGoi);
            }
            try {
                runnable.run();
            } finally {
                MDC.clear();
            }
        };
    }
}
