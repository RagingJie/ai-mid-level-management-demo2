package com.example.aiplatform.agent.domain;

/**
 * 与模型厂商无关的统一调用结果。
 *
 * @param answer 已脱敏的回答文本
 * @param provider 实际模型提供方
 * @param model 实际模型名称
 */
public record AgentResult(String answer, String provider, String model) {

    /**
     * 校验适配器返回的必要结果。
     */
    public AgentResult {
        if (answer == null || answer.isBlank()) {
            throw new IllegalArgumentException("answer 不能为空");
        }
        if (provider == null || provider.isBlank() || model == null || model.isBlank()) {
            throw new IllegalArgumentException("provider 和 model 不能为空");
        }
    }
}
