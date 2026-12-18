package com.example.aiplatform.agent.infrastructure.deepseek;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.spi.AgentProviderAdapter;
import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.config.RagProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/**
 * DeepSeek 官方 OpenAI 兼容接口适配器，是业务层与具体底座之间的隔离边界。
 */
@Component
public class DeepSeekAdapter implements AgentProviderAdapter {

    /** 适配器路由名称。 */
    private static final String PROVIDER = "deepseek";

    /** Spring 同步 HTTP 客户端。 */
    private final RestClient restClient;

    /** DeepSeek 类型安全配置。 */
    private final RagProperties.DeepSeek properties;

    /**
     * 使用配置好的 RestClient 构建器创建适配器，超时由 DeepSeekHttpConfiguration 统一管理。
     *
     * @param restClientBuilder 带超时配置的 HTTP 客户端构建器
     * @param ragProperties 应用配置
     */
    public DeepSeekAdapter(RestClient.Builder restClientBuilder, RagProperties ragProperties) {
        this.properties = ragProperties.deepseek();
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .build();
    }

    /**
     * 返回适配器路由名称。
     *
     * @return deepseek
     */
    @Override
    public String provider() {
        return PROVIDER;
    }

    /**
     * 调用 DeepSeek 非流式聊天接口；不自动重试，避免重复计费。
     *
     * @param command 统一 Agent 命令
     * @return 统一 Agent 结果
     */
    @Override
    public AgentResult chat(AgentCommand command) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new BusinessException(50301, HttpStatus.SERVICE_UNAVAILABLE,
                    "未配置 DEEPSEEK_API_KEY，暂时无法调用模型");
        }
        DeepSeekChatRequest request = DeepSeekChatRequest.from(
                command, properties.model(), properties.temperature(), properties.maxTokens());
        try {
            DeepSeekChatResponse response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey().trim())
                    .body(request)
                    .retrieve()
                    .onStatus(status -> status.value() == 401 || status.value() == 403,
                            (httpRequest, httpResponse) -> {
                                throw new BusinessException(50202, HttpStatus.BAD_GATEWAY,
                                        "模型服务认证失败，请检查密钥配置");
                            })
                    .onStatus(status -> status.value() == 429,
                            (httpRequest, httpResponse) -> {
                                throw new BusinessException(50302, HttpStatus.SERVICE_UNAVAILABLE,
                                        "模型服务当前限流，请稍后重试");
                            })
                    .onStatus(status -> status.isError(),
                            (httpRequest, httpResponse) -> {
                                throw new BusinessException(50201, HttpStatus.BAD_GATEWAY,
                                        "模型服务返回异常状态: " + httpResponse.getStatusCode().value());
                            })
                    .body(DeepSeekChatResponse.class);
            return toAgentResult(response);
        } catch (BusinessException exception) {
            throw exception;
        } catch (ResourceAccessException exception) {
            throw new BusinessException(50201, HttpStatus.BAD_GATEWAY, "模型服务连接或读取超时");
        } catch (RestClientException exception) {
            throw new BusinessException(50201, HttpStatus.BAD_GATEWAY, "模型服务调用失败");
        }
    }

    /**
     * 校验并转换 DeepSeek 私有响应，避免把空内容或私有结构泄漏给上层。
     *
     * @param response DeepSeek 响应
     * @return 统一 Agent 结果
     */
    private AgentResult toAgentResult(DeepSeekChatResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new BusinessException(50203, HttpStatus.BAD_GATEWAY, "模型服务未返回有效回答");
        }
        List<DeepSeekChatResponse.Choice> choices = response.choices();
        DeepSeekChatResponse.Message message = choices.get(0).message();
        if (message == null || message.content() == null || message.content().isBlank()) {
            throw new BusinessException(50203, HttpStatus.BAD_GATEWAY, "模型服务返回了空回答");
        }
        String responseModel = response.model() == null || response.model().isBlank()
                ? properties.model()
                : response.model();
        return new AgentResult(message.content(), PROVIDER, responseModel);
    }
}
