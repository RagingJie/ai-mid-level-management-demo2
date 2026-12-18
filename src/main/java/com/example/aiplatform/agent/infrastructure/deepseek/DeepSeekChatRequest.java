package com.example.aiplatform.agent.infrastructure.deepseek;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * DeepSeek 聊天补全请求，仅在适配层使用。
 *
 * @param model 模型名称
 * @param messages 系统与用户消息
 * @param temperature 输出随机性
 * @param maxTokens 最大输出令牌数
 * @param stream 是否流式输出，本原型固定为 false
 */
public record DeepSeekChatRequest(
        String model,
        List<Message> messages,
        Double temperature,
        @JsonProperty("max_tokens") Integer maxTokens,
        Boolean stream) {

    /**
     * 将统一 Agent 命令转换为 DeepSeek 私有请求。
     *
     * @param command 统一命令
     * @param model 配置的模型名称
     * @param temperature 输出随机性
     * @param maxTokens 最大输出令牌数
     * @return DeepSeek 请求对象
     */
    public static DeepSeekChatRequest from(AgentCommand command, String model, Double temperature, Integer maxTokens) {
        List<Message> messages = List.of(
                new Message("system", command.systemPrompt()),
                new Message("user", command.userPrompt()));
        return new DeepSeekChatRequest(model, messages, temperature, maxTokens, false);
    }

    /**
     * OpenAI 兼容消息结构。
     *
     * @param role 消息角色
     * @param content 消息内容
     */
    public record Message(String role, String content) {
    }
}
