package com.example.aiplatform.common.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Logback 消息脱敏转换器测试。
 */
class MaskingMessageConverterTest {

    /**
     * 验证控制台和文件共用的转换器会移除手机号及密钥。
     */
    @Test
    void shouldMaskLogbackFormattedMessage() {
        LoggerContext context = new LoggerContext();
        Logger logger = context.getLogger(MaskingMessageConverterTest.class);
        LoggingEvent event = new LoggingEvent();
        event.setLoggerName(logger.getName());
        event.setLevel(Level.INFO);
        event.setMessage("phone=13800138000 apiKey=test-secret");
        MaskingMessageConverter converter = new MaskingMessageConverter();

        String masked = converter.convert(event);

        assertThat(masked).doesNotContain("13800138000", "test-secret");
        assertThat(masked).contains("phone=***", "apiKey=***");
    }
}
