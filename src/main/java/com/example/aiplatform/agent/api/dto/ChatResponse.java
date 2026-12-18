package com.example.aiplatform.agent.api.dto;

/**
 * 通用对话响应。
 *
 * @param answer 脱敏后的模型回答
 * @param provider 模型提供方
 * @param model 模型名称
 */
public record ChatResponse(String answer, String provider, String model) {
}
