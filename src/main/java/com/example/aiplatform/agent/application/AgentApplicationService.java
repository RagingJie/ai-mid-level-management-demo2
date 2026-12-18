package com.example.aiplatform.agent.application;

import com.example.aiplatform.agent.api.dto.ChatRequest;
import com.example.aiplatform.agent.api.dto.ChatResponse;
import com.example.aiplatform.agent.domain.AgentCommand;
import com.example.aiplatform.agent.domain.AgentResult;
import com.example.aiplatform.agent.gateway.AgentGateway;
import org.springframework.stereotype.Service;

/**
 * 通用对话应用服务，只依赖统一网关，不感知 DeepSeek 请求格式。
 */
@Service
public class AgentApplicationService {

    /** 统一 Agent 网关。 */
    private final AgentGateway agentGateway;

    /**
     * 注入统一 Agent 网关。
     *
     * @param agentGateway 统一网关
     */
    public AgentApplicationService(AgentGateway agentGateway) {
        this.agentGateway = agentGateway;
    }

    /**
     * 执行普通对话并映射为接口响应。
     *
     * @param request 对话请求
     * @return 对话响应
     */
    public ChatResponse chat(ChatRequest request) {
        AgentResult result = agentGateway.chat(new AgentCommand("DIRECT_CHAT", null, request.message()));
        return new ChatResponse(result.answer(), result.provider(), result.model());
    }
}
