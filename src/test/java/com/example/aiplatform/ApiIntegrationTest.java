package com.example.aiplatform;

import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.gateway.AgentGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 全 Spring 上下文接口测试；@MockitoBean 只替换模型网关，不发送真实 DeepSeek 请求。
 */
@SpringBootTest(properties = "rag.document.upload-dir=./target/test-uploads")
@AutoConfigureMockMvc
class ApiIntegrationTest {

    /** Spring MVC 接口测试客户端。 */
    @Autowired
    private MockMvc mockMvc;

    /** 模拟模型网关，保证测试无需密钥且结果确定。 */
    @MockitoBean
    private AgentGateway agentGateway;

    /**
     * 为涉及 RAG 或普通对话的测试准备固定模型结果。
     */
    @BeforeEach
    void setUp() {
        when(agentGateway.chat(any())).thenReturn(
                new AgentResult("根据资料，申请条件包括成绩优秀。", "deepseek", "deepseek-flash"));
    }

    /**
     * 验证学生接口返回完整脱敏数据并生成追踪响应头。
     */
    @Test
    void shouldReturnMaskedStudentProfile() throws Exception {
        String response = mockMvc.perform(get("/api/v1/students/S2024001/profile"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("张*明"))
                .andExpect(jsonPath("$.data.phone").value("138****8000"))
                .andExpect(jsonPath("$.data.idNumber").value("110101********1238"))
                .andExpect(jsonPath("$.data.email").value("z***@example.com"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(response).doesNotContain("13800138000", "110101200601011238", "zhangxm@example.com");
    }

    /**
     * 验证不存在学生返回统一 404 错误。
     */
    @Test
    void shouldReturnNotFoundForUnknownStudent() throws Exception {
        mockMvc.perform(get("/api/v1/students/S9999999/profile"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    /**
     * 验证通用对话通过统一网关返回提供方和模型信息。
     */
    @Test
    void shouldCallUnifiedGatewayForDirectChat() throws Exception {
        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"你好\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.provider").value("deepseek"))
                .andExpect(jsonPath("$.data.model").value("deepseek-flash"));
        verify(agentGateway).chat(any());
    }

    /**
     * 验证上传、检索召回和 RAG 问答的完整链路。
     */
    @Test
    void shouldUploadSearchAndAnswerWithSources() throws Exception {
        String document = "# 奖学金制度\n奖学金申请条件：全日制在校学生，学习成绩优秀，并完成家庭经济困难认定。";
        MockMultipartFile file = new MockMultipartFile("file", "scholarship.md", "text/markdown",
                document.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/rag/documents").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.chunkCount").value(1));

        mockMvc.perform(post("/api/v1/rag/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"奖学金申请条件是什么\",\"topK\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].fileName").value("scholarship.md"))
                .andExpect(jsonPath("$.data[0].content").value(org.hamcrest.Matchers.containsString("奖学金申请条件")));

        mockMvc.perform(post("/api/v1/rag/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"奖学金申请条件是什么\",\"topK\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.degraded").value(false))
                .andExpect(jsonPath("$.data.sources[0].chunkId").exists())
                .andExpect(jsonPath("$.data.answer").value("根据资料，申请条件包括成绩优秀。"));
    }

    /**
     * 验证零向量问题不会误召回，也不会调用模型。
     */
    @Test
    void shouldDegradeWhenNothingIsRetrieved() throws Exception {
        mockMvc.perform(post("/api/v1/rag/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"🤖🤖🤖\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.degraded").value(true))
                .andExpect(jsonPath("$.data.answer").value(org.hamcrest.Matchers.containsString("未检索到")));
        verify(agentGateway, never()).chat(any());
    }

    /**
     * 验证敏感词在本地检索和模型调用之前被拦截。
     */
    @Test
    void shouldRejectSensitiveWord() throws Exception {
        mockMvc.perform(post("/api/v1/rag/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"敏感词示例\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
        verify(agentGateway, never()).chat(any());
    }

    /**
     * 验证不支持的文件类型返回 415。
     */
    @Test
    void shouldRejectUnsupportedDocumentType() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "rules.pdf", "application/pdf", new byte[]{1});

        mockMvc.perform(multipart("/api/v1/rag/documents").file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value(41501));
    }

    /**
     * 验证健康检查仅暴露必要状态。
     */
    @Test
    void shouldExposeHealthEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
