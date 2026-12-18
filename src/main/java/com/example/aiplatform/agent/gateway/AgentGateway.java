package com.example.aiplatform.agent.gateway;

import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;

/**
 * 上层业务唯一依赖的 Agent 网关接口。
 */
public interface AgentGateway {

    /**
     * 执行一次非流式模型对话。
     *
     * @param command 统一调用命令
     * @return 脱敏后的统一结果
     */
    AgentResult chat(AgentCommand command);
}
