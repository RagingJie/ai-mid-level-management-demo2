package com.example.aiplatform.rag.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * RAG 检索或问答请求。
 *
 * @param question 用户问题
 * @param topK 可选召回数量，范围 1 到 10
 */
public record RagQueryRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 2000, message = "问题不能超过 2000 字符")
        String question,
        @Min(value = 1, message = "topK 最小为 1")
        @Max(value = 10, message = "topK 最大为 10")
        Integer topK) {
}
