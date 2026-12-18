package com.example.aiplatform.agent.gateway;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.spi.AgentProviderAdapter;
import com.example.aiplatform.common.security.SensitiveWordValidator;
import com.example.aiplatform.support.TestProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 统一网关测试；MockitoExtension 用于自动初始化模拟适配器，不访问外部服务。
 */
@ExtendWith(MockitoExtension.class)
class UnifiedAgentGatewayTest {

    /** 模拟底座适配器。 */
    @Mock
    private AgentProviderAdapter adapter;

    /** 真实敏感词校验器所需依赖较多，此处使用模拟校验器隔离网关行为。 */
    @Mock
    private SensitiveWordValidator sensitiveWordValidator;

    /** 模拟调用审计日志。 */
    @Mock
    private AgentCallLogger callLogger;

    /** 被测统一网关。 */
    private UnifiedAgentGateway gateway;

    /**
     * 在每个测试前建立只含一个模拟底座的网关。
     */
    @BeforeEach
    void setUp() {
        when(adapter.provider()).thenReturn("deepseek");
        gateway = new UnifiedAgentGateway(java.util.List.of(adapter), TestProperties.defaults(),
                sensitiveWordValidator, callLogger);
    }

    /**
     * 验证业务命令被传给适配器，返回内容在网关统一脱敏。
     */
    @Test
    void shouldRouteAndMaskResponse() {
        when(adapter.chat(any())).thenReturn(new AgentResult("联系电话 13800138000", "deepseek", "deepseek-flash"));

        AgentResult result = gateway.chat(new AgentCommand("DIRECT_CHAT", null, "你好"));
        ArgumentCaptor<AgentCommand> commandCaptor = ArgumentCaptor.forClass(AgentCommand.class);

        verify(adapter).chat(commandCaptor.capture());
        assertThat(commandCaptor.getValue().systemPrompt()).contains("可靠的 AI 助手");
        assertThat(result.answer()).isEqualTo("联系电话 138****8000");
        verify(callLogger).success(org.mockito.ArgumentMatchers.eq("DIRECT_CHAT"),
                org.mockito.ArgumentMatchers.eq("deepseek"), org.mockito.ArgumentMatchers.eq("deepseek-flash"),
                org.mockito.ArgumentMatchers.anyLong());
    }

    /**
     * 验证适配器异常原样交给全局异常处理，并记录失败元数据。
     */
    @Test
    void shouldRecordAdapterFailure() {
        RuntimeException failure = new RuntimeException("test failure");
        when(adapter.chat(any())).thenThrow(failure);

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> gateway.chat(new AgentCommand("DIRECT_CHAT", null, "你好")))
                .isSameAs(failure);
        verify(callLogger).failure(org.mockito.ArgumentMatchers.eq("DIRECT_CHAT"),
                org.mockito.ArgumentMatchers.eq("deepseek"), org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.eq("RuntimeException"));
    }
}
