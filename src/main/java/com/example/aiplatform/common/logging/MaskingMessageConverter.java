package com.example.aiplatform.common.logging;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.example.aiplatform.common.security.SensitiveDataMasker;

/**
 * Logback 消息转换器；由 logback-spring.xml 中的 %mask 启用，在输出前脱敏。
 */
public class MaskingMessageConverter extends ClassicConverter {

    /**
     * 将格式化后的日志消息转换为脱敏文本。
     *
     * @param event 日志事件
     * @return 脱敏后的日志消息
     */
    @Override
    public String convert(ILoggingEvent event) {
        return SensitiveDataMasker.mask(event.getFormattedMessage());
    }
}
