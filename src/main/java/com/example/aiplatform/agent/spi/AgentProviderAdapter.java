package com.example.aiplatform.agent.spi;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;

/**
 * 模型底座适配器扩展点；接入新底座时实现此接口，不改上层业务。
 */
public interface AgentProviderAdapter {

    /**
     * 返回与 rag.agent.provider 对应的适配器唯一名称。
     *
     * @return 模型提供方名称
     */
    String provider();

    /**
     * 将统一命令转换为具体底座请求并返回统一结果。
     *
     * @param command 统一调用命令
     * @return 统一调用结果
     */
    AgentResult chat(AgentCommand command);
}
