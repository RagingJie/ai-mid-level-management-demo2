package com.example.aiplatform.agent.infrastructure.deepseek;

import com.example.aiplatform.config.RagProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * DeepSeek HTTP 客户端配置；独立 Bean 使超时设置不会覆盖测试中的 Mock 请求工厂。
 */
@Configuration
public class DeepSeekHttpConfiguration {

    /**
     * 创建带连接和读取超时的 RestClient 构建器；@Bean 交由 Spring 管理并参与自动配置回退。
     *
     * @param properties 应用配置
     * @return HTTP 客户端构建器
     */
    @Bean
    public RestClient.Builder restClientBuilder(RagProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) properties.deepseek().connectTimeout().toMillis());
        requestFactory.setReadTimeout((int) properties.deepseek().readTimeout().toMillis());
        return RestClient.builder().requestFactory(requestFactory);
    }
}
