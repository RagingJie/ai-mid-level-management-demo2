package com.example.aiplatform.common.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 敏感数据脱敏规则测试。
 */
class SensitiveDataMaskerTest {

    /**
     * 验证常见个人字段在一段文本中都会被脱敏。
     */
    @Test
    void shouldMaskPersonalInformation() {
        String raw = "张晓明，13800138000，110101200601011238，zhangxm@example.com";

        String masked = SensitiveDataMasker.mask(raw);

        assertThat(masked).contains("138****8000", "110101********1238", "z***@example.com");
        assertThat(masked).doesNotContain("13800138000", "110101200601011238", "zhangxm@example.com");
    }

    /**
     * 验证日志键值对和 Bearer 令牌不会保留原值。
     */
    @Test
    void shouldMaskCredentialsInLogText() {
        String raw = "apiKey=test-secret Authorization=Bearer abcdef token=hidden";

        String masked = SensitiveDataMasker.mask(raw);

        assertThat(masked).doesNotContain("test-secret", "abcdef");
        assertThat(masked).contains("apiKey=***");
    }

    /**
     * 验证中文姓名保留首尾字符。
     */
    @Test
    void shouldMaskChineseName() {
        assertThat(SensitiveDataMasker.maskName("张晓明")).isEqualTo("张*明");
        assertThat(SensitiveDataMasker.maskName("李雷")).isEqualTo("李*");
    }
}
