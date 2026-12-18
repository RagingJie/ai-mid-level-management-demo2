package com.example.aiplatform.agent.gateway;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.spi.AgentProviderAdapter;
import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.common.security.SensitiveDataMasker;
import com.example.aiplatform.common.security.SensitiveWordValidator;
import com.example.aiplatform.config.RagProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一 Agent 网关实现，负责适配器路由、敏感词过滤、结果脱敏和调用审计。
 */
@Service
public class UnifiedAgentGateway implements AgentGateway {

    /**
     * 按提供方名称索引的适配器集合。
     */
    private final Map<String, AgentProviderAdapter> adapters;

    /**
     * 类型安全配置。
     */
    private final RagProperties properties;

    /**
     * 输入敏感词校验器。
     */
    private final SensitiveWordValidator sensitiveWordValidator;

    /**
     * 模型调用审计日志。
     */
    private final AgentCallLogger callLogger;

    /**
     * 收集所有模型适配器并建立不可变路由表。
     *
     * @param providerAdapters       Spring 容器中的适配器
     * @param properties             应用配置
     * @param sensitiveWordValidator 敏感词校验器
     * @param callLogger             调用审计日志
     */
    public UnifiedAgentGateway(List<AgentProviderAdapter> providerAdapters,
                               RagProperties properties,
                               SensitiveWordValidator sensitiveWordValidator,
                               AgentCallLogger callLogger) {
        Map<String, AgentProviderAdapter> routeMap = new HashMap<>();
        for (AgentProviderAdapter adapter : providerAdapters) {
            AgentProviderAdapter previous = routeMap.putIfAbsent(adapter.provider(), adapter);
            if (previous != null) {
                throw new IllegalStateException("重复的模型适配器: " + adapter.provider());
            }
        }
        this.adapters = Map.copyOf(routeMap);
        this.properties = properties;
        this.sensitiveWordValidator = sensitiveWordValidator;
        this.callLogger = callLogger;
    }

    /**
     * 路由到当前配置的底座，统一处理输入过滤、输出脱敏和调用日志。
     *
     * @param command 统一调用命令
     * @return 脱敏后的模型结果
     */
    @Override
    public AgentResult chat(AgentCommand command) {
        sensitiveWordValidator.validate(command.userPrompt());
        String provider = properties.agent().provider();
        AgentProviderAdapter adapter = adapters.get(provider);
        if (adapter == null) {
            throw new BusinessException(50300, HttpStatus.SERVICE_UNAVAILABLE,
                    "未找到模型适配器: " + provider);
        }
        String systemPrompt = command.systemPrompt() == null || command.systemPrompt().isBlank()
                ? properties.agent().defaultSystemPrompt()
                : command.systemPrompt();
        AgentCommand normalizedCommand = new AgentCommand(command.scene(), systemPrompt, command.userPrompt());
        long startedAt = System.nanoTime();
        try {
            AgentResult result = adapter.chat(normalizedCommand);
            AgentResult maskedResult = new AgentResult(SensitiveDataMasker.mask(result.answer()),
                    result.provider(), result.model());
            callLogger.success(command.scene(), result.provider(), result.model(), elapsedMillis(startedAt));
            return maskedResult;
        } catch (RuntimeException exception) {
            callLogger.failure(command.scene(), provider, elapsedMillis(startedAt),
                    exception.getClass().getSimpleName());
            throw exception;
        }
    }

    /**
     * 将纳秒计时结果转换为毫秒。
     *
     * @param startedAt 起始纳秒时间
     * @return 已耗时毫秒数
     */
    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
