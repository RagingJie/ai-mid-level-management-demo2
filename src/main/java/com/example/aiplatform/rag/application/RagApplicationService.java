package com.example.aiplatform.rag.application;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.gateway.AgentGateway;
import com.example.aiplatform.config.RagProperties;
import com.example.aiplatform.rag.api.dto.RagQueryRequest;
import com.example.aiplatform.rag.api.dto.RagQueryResponse;
import com.example.aiplatform.rag.api.dto.SearchHit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 问答应用服务，负责召回、提示词组装、模型调用和无召回降级。
 */
@Service
public class RagApplicationService {

    /** RAG 专用系统提示词，约束模型不得脱离资料编造。 */
    private static final String RAG_SYSTEM_PROMPT = "你是知识库问答助手。只能依据给定资料回答；"
            + "资料不足时明确说无法从知识库确定，不得编造。回答使用简体中文并保持简洁。";

    /** 无可靠召回时的固定降级提示。 */
    private static final String NO_CONTEXT_ANSWER = "未检索到足够的本地知识库内容，请补充相关文档或调整问题。";

    /** 本地检索服务。 */
    private final RetrievalService retrievalService;

    /** 统一 Agent 网关。 */
    private final AgentGateway agentGateway;

    /** 最大上下文字符数。 */
    private final int maxContextChars;

    /**
     * 注入检索服务、统一网关和配置。
     *
     * @param retrievalService 本地检索服务
     * @param agentGateway 统一 Agent 网关
     * @param properties 应用配置
     */
    public RagApplicationService(RetrievalService retrievalService,
                                 AgentGateway agentGateway,
                                 RagProperties properties) {
        this.retrievalService = retrievalService;
        this.agentGateway = agentGateway;
        this.maxContextChars = properties.retrieval().maxContextChars();
    }

    /**
     * 执行检索增强问答；没有可靠召回时不调用模型，直接返回降级提示。
     *
     * @param request 问答请求
     * @return 模型回答及溯源切片
     */
    public RagQueryResponse ask(RagQueryRequest request) {
        List<SearchHit> hits = retrievalService.search(request);
        if (hits.isEmpty()) {
            return new RagQueryResponse(NO_CONTEXT_ANSWER, List.of(), null, null, true);
        }
        List<SearchHit> selectedSources = selectSources(hits);
        String userPrompt = "知识库资料：\n" + buildContext(selectedSources)
                + "\n\n用户问题：" + request.question();
        AgentResult result = agentGateway.chat(new AgentCommand("RAG_QA", RAG_SYSTEM_PROMPT, userPrompt));
        return new RagQueryResponse(result.answer(), selectedSources, result.provider(), result.model(), false);
    }

    /**
     * 按上下文字符预算选择切片，避免提示词无限增长。
     *
     * @param hits 已排序召回结果
     * @return 实际发送给模型的切片
     */
    private List<SearchHit> selectSources(List<SearchHit> hits) {
        List<SearchHit> selected = new ArrayList<>();
        int usedChars = 0;
        for (SearchHit hit : hits) {
            if (usedChars + hit.content().length() > maxContextChars) {
                continue;
            }
            selected.add(hit);
            usedChars += hit.content().length();
        }
        if (selected.isEmpty() && !hits.isEmpty()) {
            SearchHit first = hits.get(0);
            SearchHit truncated = new SearchHit(first.documentId(), first.fileName(), first.chunkId(),
                    first.content().substring(0, Math.min(first.content().length(), maxContextChars)), first.score());
            selected.add(truncated);
        }
        return selected;
    }

    /**
     * 将切片正文拼接为带溯源标识的模型上下文。
     *
     * @param sources 已选择切片
     * @return 模型上下文
     */
    private String buildContext(List<SearchHit> sources) {
        StringBuilder context = new StringBuilder();
        for (int index = 0; index < sources.size(); index++) {
            SearchHit source = sources.get(index);
            context.append("[资料").append(index + 1).append("，chunkId=")
                    .append(source.chunkId()).append("]\n")
                    .append(source.content()).append('\n');
        }
        return context.toString();
    }
}
