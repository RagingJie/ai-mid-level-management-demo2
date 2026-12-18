package com.example.aiplatform.rag.application;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.gateway.AgentGateway;
import com.example.aiplatform.rag.api.dto.RagQueryRequest;
import com.example.aiplatform.rag.api.dto.RagQueryResponse;
import com.example.aiplatform.rag.api.dto.SearchHit;
import com.example.aiplatform.support.TestProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RAG 问答编排测试。
 */
class RagApplicationServiceTest {

    /** 模拟本地检索服务。 */
    private final RetrievalService retrievalService = mock(RetrievalService.class);

    /** 模拟统一 Agent 网关。 */
    private final AgentGateway agentGateway = mock(AgentGateway.class);

    /** 被测 RAG 应用服务。 */
    private final RagApplicationService service = new RagApplicationService(
            retrievalService, agentGateway, TestProperties.defaults());

    /**
     * 验证无召回时直接降级且不产生模型调用费用。
     */
    @Test
    void shouldDegradeWithoutCallingModelWhenNoHit() {
        RagQueryRequest request = new RagQueryRequest("没有资料的问题", 3);
        when(retrievalService.search(request)).thenReturn(List.of());

        RagQueryResponse response = service.ask(request);

        assertThat(response.degraded()).isTrue();
        assertThat(response.answer()).contains("未检索到");
        verify(agentGateway, never()).chat(any());
    }

    /**
     * 验证召回切片和问题都进入统一命令，并保留来源信息。
     */
    @Test
    void shouldBuildGroundedPromptAndReturnSources() {
        RagQueryRequest request = new RagQueryRequest("奖学金条件", 3);
        SearchHit hit = new SearchHit("doc-1", "rules.md", "doc-1-1", "奖学金申请条件包括成绩优秀。", 0.8D);
        when(retrievalService.search(request)).thenReturn(List.of(hit));
        when(agentGateway.chat(any())).thenReturn(new AgentResult("需要成绩优秀。", "deepseek", "deepseek-flash"));

        RagQueryResponse response = service.ask(request);
        ArgumentCaptor<AgentCommand> commandCaptor = ArgumentCaptor.forClass(AgentCommand.class);

        verify(agentGateway).chat(commandCaptor.capture());
        assertThat(commandCaptor.getValue().userPrompt()).contains("奖学金申请条件包括成绩优秀。", "奖学金条件");
        assertThat(commandCaptor.getValue().systemPrompt()).contains("只能依据给定资料");
        assertThat(response.sources()).containsExactly(hit);
        assertThat(response.degraded()).isFalse();
    }
}
