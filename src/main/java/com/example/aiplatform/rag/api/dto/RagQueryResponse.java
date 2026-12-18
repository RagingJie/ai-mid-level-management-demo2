package com.example.aiplatform.rag.api.dto;

import java.util.List;

/**
 * RAG 问答响应。
 *
 * @param answer 脱敏后的回答或降级提示
 * @param sources 本次使用的知识切片
 * @param provider 模型提供方，未调用模型时为 null
 * @param model 模型名称，未调用模型时为 null
 * @param degraded 是否因无可靠召回而降级
 */
public record RagQueryResponse(String answer, List<SearchHit> sources, String provider, String model,
                               boolean degraded) {

    /**
     * 将来源列表设为不可变，避免响应被外部修改。
     */
    public RagQueryResponse {
        sources = List.copyOf(sources);
    }
}
