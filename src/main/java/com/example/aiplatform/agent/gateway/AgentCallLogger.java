package com.example.aiplatform.agent.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 模型调用审计日志；只记录元数据，不记录提示词、回答和密钥。
 */
@Component
public class AgentCallLogger {

    /** 模型调用日志记录器。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(AgentCallLogger.class);

    /**
     * 记录成功的模型调用。
     *
     * @param scene 业务场景
     * @param provider 模型提供方
     * @param model 模型名称
     * @param elapsedMillis 调用耗时
     */
    public void success(String scene, String provider, String model, long elapsedMillis) {
        LOGGER.info("模型调用成功，scene={}, provider={}, model={}, elapsedMs={}",
                scene, provider, model, elapsedMillis);
    }

    /**
     * 记录失败的模型调用，仅保留异常类型，避免错误消息携带敏感数据。
     *
     * @param scene 业务场景
     * @param provider 模型提供方
     * @param elapsedMillis 调用耗时
     * @param exceptionType 异常类型
     */
    public void failure(String scene, String provider, long elapsedMillis, String exceptionType) {
        LOGGER.warn("模型调用失败，scene={}, provider={}, elapsedMs={}, errorType={}",
                scene, provider, elapsedMillis, exceptionType);
    }
}
