package com.example.aiplatform.agent.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 通用对话请求。
 *
 * @param message 用户问题，最长 4000 字符
 */
public record ChatRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 4000, message = "问题不能超过 4000 字符")
        String message) {
}
