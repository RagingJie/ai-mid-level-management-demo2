package com.example.aiplatform;

import com.example.aiplatform.config.RagProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * 应用启动入口；@EnableConfigurationProperties 用于启用 rag 前缀的类型安全配置。
 */
@SpringBootApplication
@EnableConfigurationProperties(RagProperties.class)
public class AiPlatformApplication {

    /**
     * 启动 Spring Boot 应用。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(AiPlatformApplication.class, args);
    }
}
