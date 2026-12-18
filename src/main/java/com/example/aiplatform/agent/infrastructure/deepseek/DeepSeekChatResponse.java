package com.example.aiplatform.agent.infrastructure.deepseek;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * DeepSeek 聊天补全响应；@JsonIgnoreProperties 允许官方新增字段而不破坏本原型。
 *
 * @param id 调用标识
 * @param model 实际模型名称
 * @param choices 候选回答列表
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DeepSeekChatResponse(String id, String model, List<Choice> choices) {

    /**
     * 候选回答。
     *
     * @param index 候选序号
     * @param message 助手消息
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(Integer index, Message message) {
    }

    /**
     * 助手消息。
     *
     * @param role 消息角色
     * @param content 最终回答内容
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(String role, String content) {
    }
}
