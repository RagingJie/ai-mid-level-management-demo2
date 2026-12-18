package com.example.aiplatform.agent.infrastructure.deepseek;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.support.TestProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

/**
 * DeepSeek HTTP 协议适配测试，使用 MockRestServiceServer 替代真实网络。
 */
class DeepSeekAdapterTest {

    /** 模拟 DeepSeek HTTP 服务。 */
    private MockRestServiceServer server;

    /** 被测 DeepSeek 适配器。 */
    private DeepSeekAdapter adapter;

    /**
     * 为每个测试创建独立 HTTP 模拟服务和带测试密钥的适配器。
     */
    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new DeepSeekAdapter(builder, TestProperties.withApiKey("test-key"));
    }

    /**
     * 验证请求路径、认证头、消息结构和成功响应转换。
     */
    @Test
    void shouldCallDeepSeekCompatibleEndpoint() {
        server.expect(requestTo("https://api.deepseek.com/chat/completions"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("deepseek-flash"))
                .andExpect(jsonPath("$.stream").value(false))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].content").value("你好"))
                .andRespond(withSuccess("{\"id\":\"chat-1\",\"model\":\"deepseek-flash\","
                        + "\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"你好，同学\"}}]}",
                        MediaType.APPLICATION_JSON));

        AgentResult result = adapter.chat(new AgentCommand("DIRECT_CHAT", "你是助手", "你好"));

        assertThat(result.answer()).isEqualTo("你好，同学");
        assertThat(result.provider()).isEqualTo("deepseek");
        server.verify();
    }

    /**
     * 验证 401 被映射为稳定的认证错误，不透出第三方响应正文。
     */
    @Test
    void shouldMapAuthenticationFailure() {
        server.expect(requestTo("https://api.deepseek.com/chat/completions"))
                .andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> adapter.chat(new AgentCommand("DIRECT_CHAT", "你是助手", "你好")))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getCode())
                .isEqualTo(50202);
        server.verify();
    }

    /**
     * 验证缺少环境变量时在发起网络请求前快速失败。
     */
    @Test
    void shouldRejectMissingApiKey() {
        DeepSeekAdapter missingKeyAdapter = new DeepSeekAdapter(RestClient.builder(), TestProperties.defaults());

        assertThatThrownBy(() -> missingKeyAdapter.chat(new AgentCommand("DIRECT_CHAT", "你是助手", "你好")))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getCode())
                .isEqualTo(50301);
    }
}
