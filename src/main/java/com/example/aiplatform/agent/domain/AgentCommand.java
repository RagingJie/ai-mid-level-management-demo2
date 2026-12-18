package com.example.aiplatform.agent.domain;

/**
 * 与模型厂商无关的统一调用命令。
 *
 * @param scene 业务场景标识
 * @param systemPrompt 系统提示词，为空时使用全局默认值
 * @param userPrompt 用户提示词
 */
public record AgentCommand(String scene, String systemPrompt, String userPrompt) {

    /**
     * 校验跨适配器调用的必要字段。
     */
    public AgentCommand {
        if (scene == null || scene.isBlank()) {
            throw new IllegalArgumentException("scene 不能为空");
        }
        if (userPrompt == null || userPrompt.isBlank()) {
            throw new IllegalArgumentException("userPrompt 不能为空");
        }
    }
}
