package com.example.aiplatform.common.logging;

import ch.qos.logback.classic.pattern.ThrowableProxyConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.example.aiplatform.common.security.SensitiveDataMasker;

/**
 * Logback 异常转换器；由 %maskEx 启用，对异常消息和堆栈中的敏感文本再次脱敏。
 */
public class MaskingThrowableConverter extends ThrowableProxyConverter {

    /**
     * 转换异常堆栈并执行统一脱敏。
     *
     * @param event 日志事件
     * @return 脱敏后的异常堆栈
     */
    @Override
    public String convert(ILoggingEvent event) {
        return SensitiveDataMasker.mask(super.convert(event));
    }
}
