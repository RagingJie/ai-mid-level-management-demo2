package com.example.aiplatform.support;

import com.example.aiplatform.config.RagProperties;

/**
 * 测试配置工厂，集中复用开发环境默认值。
 */
public final class TestProperties {

    /**
     * 工具类不允许实例化。
     */
    private TestProperties() {
    }

    /**
     * 创建全部使用默认值的配置。
     *
     * @return 默认测试配置
     */
    public static RagProperties defaults() {
        return new RagProperties(null, null, null, null, null, null, null);
    }

    /**
     * 创建带指定 DeepSeek 密钥的测试配置。
     *
     * @param apiKey 测试密钥
     * @return 测试配置
     */
    public static RagProperties withApiKey(String apiKey) {
        RagProperties defaults = defaults();
        RagProperties.DeepSeek deepSeek = defaults.deepseek();
        return new RagProperties(defaults.agent(),
                new RagProperties.DeepSeek(deepSeek.baseUrl(), apiKey, deepSeek.model(),
                        deepSeek.connectTimeout(), deepSeek.readTimeout(), deepSeek.maxTokens(), deepSeek.temperature()),
                defaults.document(), defaults.retrieval(), defaults.student(), defaults.security(), defaults.logging());
    }
}
